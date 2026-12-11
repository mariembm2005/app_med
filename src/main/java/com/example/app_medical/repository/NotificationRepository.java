package com.example.app_medical.repository;

import com.example.app_medical.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByPatientIdOrderByDateCreationDesc(Long patientId);

    long countByPatientIdAndLueFalse(Long patientId);

    List<Notification> findByPatientIdAndLueFalse(Long patientId);
}