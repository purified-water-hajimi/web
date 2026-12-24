package com.example.shop;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProductMapper {

    @Select("SELECT id, name, category, price FROM products ORDER BY id")
    List<Product> list();

    @Select("SELECT id, name, category, price FROM products WHERE id = #{id}")
    Product find(long id);
}
