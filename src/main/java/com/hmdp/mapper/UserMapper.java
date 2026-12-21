package com.hmdp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    @Select("""
            <script>
            SELECT id, nick_name, icon FROM tb_user WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<UserDTO> findProfiles(@Param("ids") List<Long> ids);

    @Select("SELECT id, nick_name, icon FROM tb_user WHERE id = #{userId}")
    UserDTO findProfile(long userId);

}