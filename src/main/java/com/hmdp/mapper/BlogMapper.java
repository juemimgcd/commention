package com.hmdp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmdp.entity.Blog;
import com.hmdp.vo.BlogVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface BlogMapper extends BaseMapper<Blog> {

    List<BlogVO> hotPage(Page<BlogVO> page, @Param("viewerId") Long viewerId);

    BlogVO findDetail(@Param("id") long id, @Param("viewerId") Long viewerId);

    List<BlogVO> feedBlogs(@Param("ids") List<Long> ids, @Param("viewerId") long viewerId);

    @Update("UPDATE tb_blog SET comments = COALESCE(comments, 0) + 1 WHERE id = #{id}")
    int incrementComments(long id);

    @Select("SELECT id FROM tb_blog WHERE id = #{id} FOR UPDATE")
    Long lockBlog(long id);

    @Insert("INSERT INTO tb_blog_like(blog_id, user_id, liked_at) VALUES(#{blogId}, #{userId}, #{time})")
    void addLike(@Param("blogId") long blogId, @Param("userId") long userId, @Param("time") long time);

    @Delete("DELETE FROM tb_blog_like WHERE blog_id = #{blogId} AND user_id = #{userId}")
    int removeLike(@Param("blogId") long blogId, @Param("userId") long userId);

    @Update("UPDATE tb_blog SET liked = COALESCE(liked, 0) + #{delta} WHERE id = #{id}")
    void changeLikeCount(@Param("id") long id, @Param("delta") int delta);

    record RankedLike(String member, long score) {}

    @Select("""
            SELECT CAST(user_id AS CHAR) AS member, liked_at AS score FROM tb_blog_like
            WHERE blog_id = #{blogId} ORDER BY liked_at, CAST(user_id AS BINARY) LIMIT #{limit}
            """)
    List<RankedLike> firstLikes(@Param("blogId") long blogId, @Param("limit") int limit);
}