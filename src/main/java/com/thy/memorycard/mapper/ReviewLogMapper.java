package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.ReviewLog;
import com.thy.memorycard.vo.DailyStatVO;
import com.thy.memorycard.vo.QualityStatVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface ReviewLogMapper {

    /** 记一次复习：id 自增交给数据库，不回填。 */
    @Insert("INSERT INTO review_log (user_id, card_id, review_time, quality, interval_days) "
            + "VALUES (#{userId}, #{cardId}, #{reviewTime}, #{quality}, #{intervalDays})")
    int insert(ReviewLog reviewLog);


    /** 按日复习次数：user_id 必带；别名对齐 VO 字段名。 */
    @Select("SELECT DATE(review_time) AS date, COUNT(*) AS count "
            + "FROM review_log WHERE user_id = #{userId} "
            + "GROUP BY DATE(review_time) ORDER BY date")
    List<DailyStatVO> dailyStats(@Param("userId") Long userId);

    /** 评分分布：user_id 必带；只返回有记录的评分，缺失 0~5 的行由 service 补齐。 */
    @Select("SELECT quality, COUNT(*) AS count "
            + "FROM review_log WHERE user_id = #{userId} "
            + "GROUP BY quality")
    List<QualityStatVO> qualityStats(@Param("userId") Long userId);


    @Select("select DISTINCT date(review_time)  FROM review_log WHERE user_id = #{userId} ORDER BY date(review_time) DESC")
    List<LocalDate> streak(@Param("userId") Long userId);

}
