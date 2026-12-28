package com.example.shop;

import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface SellerMapper {
    record Row(long id, String name, String category, BigDecimal price, boolean listed) {}

    @Select("SELECT pass_hash FROM sellers WHERE login=#{login}")
    String hash(String login);

    @Update("UPDATE sellers SET pass_hash=#{hash} WHERE login='seller' AND pass_hash IS NULL")
    int setup(String hash);

    @Select("SELECT id,name,category,price,listed FROM products WHERE owner=#{owner} ORDER BY id DESC")
    List<Row> list(String owner);

    @Select("SELECT id,name,category,price,listed FROM products WHERE owner=#{owner} AND id=#{id}")
    Row owned(@Param("owner") String owner, @Param("id") long id);

    @Insert("""
            INSERT INTO products(owner,name,category,price)
            VALUES (#{owner},#{item.name},#{item.category},#{item.price})
            """)
    void add(@Param("owner") String owner, @Param("item") Item item);

    @Update("""
            UPDATE products SET name=#{item.name},category=#{item.category},price=#{item.price}
            WHERE id=#{id} AND owner=#{owner}
            """)
    int edit(@Param("owner") String owner, @Param("id") long id, @Param("item") Item item);

    @Update("UPDATE products SET listed=#{listed} WHERE id=#{id} AND owner=#{owner}")
    int toggle(@Param("owner") String owner, @Param("id") long id, @Param("listed") boolean listed);
}
