package com.clothshop;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategoryOrderByIdDesc(String category);
    List<Product> findTop8ByOrderByIdDesc();
    long countByCategory(String category);
    Optional<Product> findFirstByCategoryOrderByIdDesc(String category);
    List<Product> findTop4ByCategoryAndIdNotOrderByIdDesc(String category, Long id);

    @Query("select p from Product p where lower(p.name) like lower(concat('%', :q, '%')) " +
           "or lower(p.category) like lower(concat('%', :q, '%')) " +
           "or lower(p.color) like lower(concat('%', :q, '%')) " +
           "or lower(p.fabric) like lower(concat('%', :q, '%')) order by p.id desc")
    List<Product> search(@Param("q") String q);
}
