package com.upheadmanagment.millmitra.service.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.LoadingScheduleDTO;
import com.upheadmanagment.millmitra.entity.sauda.sales.LoadingSchedule;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.sauda.sales.LoadingScheduleRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoadingScheduleService extends BaseService {

    private final LoadingScheduleRepo loadingScheduleRepo;

    @Transactional
    public LoadingScheduleDTO createSchedule(LoadingScheduleDTO dto) {
        LoadingSchedule schedule = LoadingSchedule.builder()
                .saudaId(dto.getSaudaId())
                .scheduledDate(dto.getScheduledDate())
                .quantity(dto.getQuantity())
                .remarks(dto.getRemarks())
                .status("PENDING")
                .build();
        return modelMapper.map(loadingScheduleRepo.save(schedule), LoadingScheduleDTO.class);
    }

    public List<LoadingScheduleDTO> getSchedulesBySauda(Long saudaId) {
        return loadingScheduleRepo.findAllBySaudaIdAndDeletedFalse(saudaId).stream()
                .map(s -> modelMapper.map(s, LoadingScheduleDTO.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public LoadingScheduleDTO updateSchedule(Long id, LoadingScheduleDTO dto) throws EntityNotFoundException {
        LoadingSchedule schedule = loadingScheduleRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Loading schedule not found with id: " + id));
        
        PartialUpdateUtil.updateIfNotNull(dto.getScheduledDate(), schedule::setScheduledDate);
        PartialUpdateUtil.updateIfNotNull(dto.getQuantity(), schedule::setQuantity);
        PartialUpdateUtil.updateIfNotNull(dto.getRemarks(), schedule::setRemarks);
        PartialUpdateUtil.updateIfNotNull(dto.getStatus(), schedule::setStatus);

        return modelMapper.map(loadingScheduleRepo.save(schedule), LoadingScheduleDTO.class);
    }

    @Transactional
    public void deleteSchedule(Long id) throws EntityNotFoundException {
        LoadingSchedule schedule = loadingScheduleRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Loading schedule not found with id: " + id));
        schedule.setDeleted(true);
        loadingScheduleRepo.save(schedule);
    }
}
