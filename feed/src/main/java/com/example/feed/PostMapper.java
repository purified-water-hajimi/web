package com.example.feed;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PostMapper {
    record Post(long id, String author, String body, String art, String stamp,
                long likes, boolean liked, long replies) {}
    record Reply(String author, String body) {}

    @Select("""
            SELECT p.id,p.author,p.body,p.art,DATE_FORMAT(p.created_at,'%m-%d %H:%i') stamp,
                (SELECT COUNT(*) FROM likes WHERE post_id=p.id) likes,
                EXISTS(SELECT 1 FROM likes WHERE post_id=p.id AND visitor=#{who}) liked,
                (SELECT COUNT(*) FROM replies WHERE post_id=p.id) replies
            FROM posts p ORDER BY p.id DESC
            """)
    List<Post> list(String who);

    @Insert("INSERT INTO posts(author,body,art) VALUES (#{who},#{body},#{art})")
    void publish(@Param("who") String who, @Param("body") String body, @Param("art") String art);

    @Select("SELECT EXISTS(SELECT 1 FROM posts WHERE id=#{id})")
    boolean exists(long id);

    @Insert("INSERT INTO likes VALUES (#{id},#{who}) ON DUPLICATE KEY UPDATE visitor=likes.visitor")
    void like(@Param("id") long id, @Param("who") String who);

    @Delete("DELETE FROM likes WHERE post_id=#{id} AND visitor=#{who}")
    void unlike(@Param("id") long id, @Param("who") String who);

    @Insert("INSERT INTO replies(post_id,author,body) VALUES (#{id},#{who},#{body})")
    void reply(@Param("id") long id, @Param("who") String who, @Param("body") String body);

    @Select("SELECT author,body FROM replies WHERE post_id=#{id} ORDER BY id")
    List<Reply> replies(long id);
}
