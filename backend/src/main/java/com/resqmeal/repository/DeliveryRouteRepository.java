package com.resqmeal.repository;

import com.resqmeal.entity.DeliveryRoute;
import com.resqmeal.enums.RouteStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryRouteRepository extends JpaRepository<DeliveryRoute, Long> {
    List<DeliveryRoute> findByCourierIdOrderByCreatedAtDesc(Long courierId);
    List<DeliveryRoute> findByStatusOrderByCreatedAtDesc(RouteStatus status);
    List<DeliveryRoute> findAllByOrderByCreatedAtDesc();
}
