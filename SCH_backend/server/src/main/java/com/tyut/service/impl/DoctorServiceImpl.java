package com.tyut.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tyut.constant.AccountConstant;
import com.tyut.constant.ModuleConstant;
import com.tyut.dto.AddDoctorDTO;
import com.tyut.dto.DoctorQueryDTO;
import com.tyut.dto.DoctorScheduleUpdateDTO;
import com.tyut.entity.DoctorProfile;
import com.tyut.entity.DoctorSchedule;
import com.tyut.entity.SysUser;
import com.tyut.mapper.DoctorProfileMapper;
import com.tyut.mapper.DoctorScheduleMapper;
import com.tyut.mapper.UserMapper;
import com.tyut.result.PageResult;
import com.tyut.service.DoctorService;
import com.tyut.utils.CryptoUtil;
import com.tyut.vo.DoctorDetailVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class DoctorServiceImpl implements DoctorService {
    @Autowired
    private CryptoUtil cryptoUtil;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private DoctorProfileMapper doctorProfileMapper;
    @Autowired
    private DoctorScheduleMapper doctorScheduleMapper;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private com.tyut.service.UserService userService;
    
    private static final String USER_CACHE_PREFIX = "sch:user:";
    // 缓存过期时间：30 分钟
    private static final long USER_CACHE_TTL = 30;

    /**
     * 添加医生
     *
     * @param addDoctorDTO
     */
    @Transactional
    @Override
    public void registerDoctor(AddDoctorDTO addDoctorDTO) {
        // 对身份证号码进行加密
        String encryptedIdCard = cryptoUtil.encodeIdCard(addDoctorDTO.getIdCard());

        SysUser sysUser = SysUser.builder()
                .username(addDoctorDTO.getUsername())
                .phone(addDoctorDTO.getPhone())
                .idCard(encryptedIdCard)
                .password(cryptoUtil.encodePassword(addDoctorDTO.getPassword()))
                .avatarUrl(addDoctorDTO.getAvatarUrl())
                .status(AccountConstant.STATUS_NORMAL)
                .isDeleted(AccountConstant.NOT_DELETE)
                .roleType(AccountConstant.ROLE_DOCTOR)
                .updateTime(LocalDateTime.now())
                .createTime(LocalDateTime.now())
                .build();
        userMapper.insert(sysUser);
        DoctorProfile doctorProfile = DoctorProfile.builder()
                .userId(sysUser.getId())
                .name(addDoctorDTO.getName())
                .specialty(addDoctorDTO.getSpecialty())
                .title(addDoctorDTO.getTitle())
                .introduction(addDoctorDTO.getIntroduction())
                .departmentId(addDoctorDTO.getDepartmentId())
                .gender(addDoctorDTO.getGender())
                .build();
        doctorProfileMapper.insert(doctorProfile);
        for (DoctorSchedule doctorSchedule : addDoctorDTO.getDoctorSchedules()) {
            doctorSchedule.setDoctorId(sysUser.getId());
            doctorSchedule.setCreateTime(LocalDateTime.now());
            doctorSchedule.setCurrentNumber(0);
            doctorSchedule.setStatus(AccountConstant.STATUS_NORMAL);
            doctorScheduleMapper.insert(doctorSchedule);
        }
    }

    @Transactional
    @Override
    public void doctorSchedule(DoctorScheduleUpdateDTO dto) {
        // 先从 Redis 缓存获取医生详情（包含旧排班信息），用于继承 currentNumber
        String doctorCacheKey = USER_CACHE_PREFIX + "doctor:" + dto.getDoctorId();
        DoctorDetailVO cachedDoctor = (DoctorDetailVO) redisTemplate.opsForValue().get(doctorCacheKey);
        List<DoctorSchedule> oldSchedules = null;
        
        if (cachedDoctor != null && cachedDoctor.getDoctorSchedules() != null) {
            oldSchedules = cachedDoctor.getDoctorSchedules();
            log.info("从缓存中获取到医生 {} 的旧排班信息，共 {} 条", dto.getDoctorId(), oldSchedules.size());
        } else {
            // 如果缓存中没有，从数据库查询
            LambdaQueryWrapper<DoctorSchedule> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(DoctorSchedule::getDoctorId, dto.getDoctorId());
            oldSchedules = doctorScheduleMapper.selectList(queryWrapper);
            log.info("从数据库中获取到医生 {} 的旧排班信息，共 {} 条", dto.getDoctorId(), oldSchedules != null ? oldSchedules.size() : 0);
        }
        
        //删除原本的排班计划
        doctorScheduleMapper.deleteByDoctorId(dto.getDoctorId());
        
        //插入新的排班计划
        List<DoctorSchedule> doctorSchedules = dto.getDoctorSchedules();
        log.info("开始插入新的排班计划，共 {} 条", doctorSchedules.size());
        
        for (DoctorSchedule doctorSchedule : doctorSchedules) {
            doctorSchedule.setDoctorId(dto.getDoctorId());
            doctorSchedule.setCreateTime(LocalDateTime.now());
            
            // 通过旧排班信息获取对应的currentNumber
            Integer inheritedCurrentNumber = 0;
            if (oldSchedules != null && !oldSchedules.isEmpty()) {
                for (DoctorSchedule oldSchedule : oldSchedules) {
                    // 根据weekDay和timeSlot匹配对应的排班记录
                    if (oldSchedule.getWeekDay() != null && doctorSchedule.getWeekDay() != null &&
                        oldSchedule.getWeekDay().equals(doctorSchedule.getWeekDay()) && 
                        oldSchedule.getTimeSlot() != null && doctorSchedule.getTimeSlot() != null &&
                        oldSchedule.getTimeSlot().equals(doctorSchedule.getTimeSlot())) {
                        inheritedCurrentNumber = oldSchedule.getCurrentNumber() != null ? oldSchedule.getCurrentNumber() : 0;
                        log.info("排班 [星期{}, {}] 继承 currentNumber: {}", 
                                doctorSchedule.getWeekDay(), 
                                doctorSchedule.getTimeSlot(), 
                                inheritedCurrentNumber);
                        break;
                    }
                }
            }
            doctorSchedule.setCurrentNumber(inheritedCurrentNumber);
            
            // 确保 weekDay 字段不为空
            if (doctorSchedule.getWeekDay() == null) {
                throw new IllegalArgumentException("排班信息中的 weekDay 不能为空");
            }
            doctorScheduleMapper.insert(doctorSchedule);
        }
        
        // 清除医生缓存（包括 sch:user:doctor:{id}）
        clearUserCache(dto.getDoctorId());
        log.info("医生 {} 的排班更新完成，已清除缓存", dto.getDoctorId());
    }

    @Override
    public PageResult list(DoctorQueryDTO queryDTO) {
        // 基础分页查询（含排班过滤）
        Page<DoctorDetailVO> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        IPage<DoctorDetailVO> pageData = doctorProfileMapper.list(page, queryDTO);

        List<DoctorDetailVO> doctors = pageData.getRecords();

        // 为每个医生查询详细的排班信息
        for (DoctorDetailVO doctor : doctors) {
            LambdaQueryWrapper<DoctorSchedule> scheduleWrapper = new LambdaQueryWrapper<>();
            scheduleWrapper.eq(DoctorSchedule::getDoctorId, doctor.getUserId())
                    .eq(DoctorSchedule::getStatus, 1);

            if (queryDTO.getWorkDay() != null) {
                Integer weekDay = queryDTO.getWorkDay().getDayOfWeek().getValue();
                scheduleWrapper.eq(DoctorSchedule::getWeekDay, weekDay);
            }
            if (queryDTO.getTimeSlot() != null) {
                scheduleWrapper.eq(DoctorSchedule::getTimeSlot, queryDTO.getTimeSlot());
            }

            List<DoctorSchedule> schedules = doctorScheduleMapper.selectList(scheduleWrapper);
            doctor.setDoctorSchedules(schedules);
        }

        return PageResult.builder()
                .total(pageData.getTotal())
                .dataList(doctors)
                .build();
    }

    @Override
    public List<DoctorSchedule> getDoctorScheduleById(Long id) {
        // 通过 UserService 获取医生详情（会自动从缓存或数据库获取）
        DoctorDetailVO doctorDetail = userService.getDoctorById(id);
        if (doctorDetail != null && doctorDetail.getDoctorSchedules() != null) {
            return doctorDetail.getDoctorSchedules();
        }
        // 如果没有排班信息，返回空列表
        return java.util.Collections.emptyList();
    }
    
    /**
     * 清除医生用户缓存
     * @param doctorId 医生 ID
     */
    private void clearUserCache(Long doctorId) {
        // 医生的缓存键为 sch:user:doctor:{id}
        String cacheKey = USER_CACHE_PREFIX + "doctor:" + doctorId;
        redisTemplate.delete(cacheKey);
        log.debug("清除医生用户缓存：key={}", cacheKey);
    }

}
