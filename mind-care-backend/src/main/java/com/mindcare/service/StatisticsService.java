package com.mindcare.service;

import com.mindcare.dto.StatisticsQueryDTO;
import com.mindcare.vo.StatisticsVO;

public interface StatisticsService {
    StatisticsVO overview(StatisticsQueryDTO query);
}
