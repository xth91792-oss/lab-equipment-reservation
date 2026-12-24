package com.lab.reservation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Reservation;

public interface ReservationService {
    Reservation create(BusinessDto.ReservationRequest req);
    Reservation approve(Long id, BusinessDto.ApprovalRequest req);
    Reservation cancel(Long id);
    Reservation checkIn(Long id);
    Page<Reservation> myPage(int page, int size);
    Page<Reservation> pendingPage(int page, int size);
    Reservation getById(Long id);
}
