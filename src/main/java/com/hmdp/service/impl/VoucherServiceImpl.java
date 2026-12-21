package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.hmdp.dto.SeckillVoucherDTO;
import com.hmdp.dto.VoucherFormDTO;
import com.hmdp.entity.SeckillVoucher;
import com.hmdp.entity.Voucher;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.SeckillActivityInitMapper;
import com.hmdp.mapper.SeckillVoucherMapper;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.mapper.VoucherMapper;
import com.hmdp.service.SeckillVoucherService;
import com.hmdp.service.VoucherService;
import com.hmdp.utils.VoucherAdminGuard;
import com.hmdp.vo.VoucherVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneOffset;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {
    private static final ZoneOffset DB_OFFSET = ZoneOffset.ofHours(8);

    private final ShopMapper shops;
    private final VoucherAdminGuard guard;
    private final VoucherMapper voucherMapper;
    private final SeckillVoucherService seckillVoucherService;
    private final SeckillVoucherMapper seckillVoucherMapper;
    private final SeckillActivityInitMapper initMapper;

    private void validate(VoucherFormDTO request) {
        guard.requireAdmin();
        if (request.getPayValue() > request.getActualValue()) {
            throw new ResponseStatusException(BAD_REQUEST, "售价不能超过面值");
        }
        if (shops.selectById(request.getShopId()) == null) throw new BusinessException("商铺不存在");
    }

    @Override
    public Long addVoucher(VoucherFormDTO request) {
        validate(request);
        Voucher voucher = BeanUtil.copyProperties(request, Voucher.class);
        voucher.setType(0);
        voucherMapper.insert(voucher);
        return voucher.getId();
    }

    @Override
    public List<VoucherVO> queryVoucherOfShop(Long shopId) {
        return voucherMapper.queryVoucherOfShop(shopId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSeckillVoucher(SeckillVoucherDTO request) {
        validate(request);
        Voucher voucher = BeanUtil.copyProperties(request, Voucher.class);
        var begin = request.getBeginTime();
        var end = request.getEndTime();
        if (begin.getNano() != 0 || end.getNano() != 0 || !end.isAfter(begin)) {
            throw new ResponseStatusException(BAD_REQUEST, "起止时间须为整秒且结束晚于开始");
        }
        // 与 JDBC 会话的 +08:00 一致。已知 begin < end，只需检查两个外侧边界。
        if (begin.toEpochSecond(DB_OFFSET) < 1 || end.toEpochSecond(DB_OFFSET) > Integer.MAX_VALUE) {
            throw new ResponseStatusException(BAD_REQUEST, "活动时间超出数据库 TIMESTAMP 范围");
        }
        voucher.setType(1);
        if (voucherMapper.insert(voucher) != 1) throw new IllegalStateException("新增券失败");
        int stock = request.getStock();
        var activity = SeckillVoucher.builder().voucherId(voucher.getId()).stock(stock)
                .beginTime(request.getBeginTime()).endTime(request.getEndTime()).build();
        seckillVoucherService.addActivity(activity);
        // 使用数据库实际保存的秒数登记快照。
        var window = seckillVoucherMapper.findWindow(voucher.getId());
        if (window == null || window.beginSecond() >= window.endSecond()
                || initMapper.register(voucher.getId(), stock, window.beginSecond(), window.endSecond()) != 1) {
            throw new IllegalStateException("创建活动初始化任务失败");
        }
        return voucher.getId();
    }
}