package com.hmdp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hmdp.entity.Follow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface FollowMapper extends BaseMapper<Follow> {

    @Insert("""
            INSERT INTO tb_follow(user_id, follow_user_id) VALUES(#{userId}, #{targetId})
            ON DUPLICATE KEY UPDATE id = id
            """)
    void ensureFollow(@Param("userId") long userId, @Param("targetId") long targetId);

    @Select("SELECT id FROM tb_user WHERE id IN (#{first}, #{second}) ORDER BY id FOR UPDATE")
    List<Long> lockOwners(@Param("first") long first, @Param("second") long second);

    @Select("SELECT follow_user_id FROM tb_follow WHERE user_id = #{userId}")
    List<String> targets(long userId);

    @Select("SELECT COUNT(*) FROM tb_follow WHERE follow_user_id = #{id}")
    long fans(long id);

    @Select("SELECT COUNT(*) FROM tb_follow WHERE user_id = #{id}")
    long followee(long id);

    @Select("SELECT user_id FROM tb_follow WHERE follow_user_id = #{authorId}")
    List<Long> fanIds(long authorId);
}