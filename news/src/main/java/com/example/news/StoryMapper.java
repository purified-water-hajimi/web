package com.example.news;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface StoryMapper {
    record Story(long id, String section, String title, String intro, String body) {}

    @Select("SELECT id, section, title, intro, body FROM stories ORDER BY id")
    List<Story> list();
}
