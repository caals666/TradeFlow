package org.tradeflow.marketdataservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.tradeflow.marketdataservice.entity.Stock;

import java.util.List;

public interface StockRepository extends JpaRepository<Stock,String> {

    List<Stock> findByActiveTrue();
}
