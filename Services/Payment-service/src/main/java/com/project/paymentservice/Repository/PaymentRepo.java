package com.project.paymentservice.Repository;

import com.project.paymentservice.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepo extends JpaRepository<Payment,String> {
    Optional<Payment> findByGatewayPaymentId(String razorPayOrderId);
}
