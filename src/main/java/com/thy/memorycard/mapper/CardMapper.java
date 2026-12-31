package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.Card;
import com.thy.memorycard.vo.ExportCardVO;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CardMapper {
    /**
     * 今日待复习：<= 含逾期（漏一天就再也捞不到）；两键排序防同日卡片顺序跳。
     */
    @Select("select id, question, answer, user_id, next_review_date, first_date, review_interval, ease_factor, repetition, subject_id, tags, version\n" +
            "FROM card WHERE user_id = #{userId} AND next_review_date <= #{today} ORDER BY next_review_date ASC, id ASC")
    List<Card> findDueCards(@Param("userId") Long userId, @Param("today") LocalDate today);


    /**
     * 写回 SM-2 算出的新状态；带 user_id 防越权；乐观锁：WHERE 比对旧 version，命中则 version + 1。
     */
    @Update("UPDATE card SET " +
            "repetition = #{repetition}, review_interval = #{reviewInterval}, " +
            "ease_factor = #{easeFactor}, next_review_date = #{nextReviewDate}, " +
            "version = version + 1 " +
            "WHERE id = #{id} AND user_id = #{userId} AND version = #{version}")
    int updateReviewState(Card card);


    /**
     * 按 id + userId 查卡；条件带 user_id 防越权，查全部列供 SM-2 用。
     */
    @Select("SELECT id, question, answer, user_id, next_review_date, first_date, " +
            "review_interval, ease_factor, repetition, subject_id, tags, version FROM card " +
            "WHERE user_id = #{userId} AND id = #{id}")
    Card selectById(@Param("id") Long id, @Param("userId") Long userId);


    /**
     * 新增卡片；只回填自增 id，不回填列默认值。
     */
    @Insert("INSERT INTO card (question, answer, user_id, next_review_date, first_date, subject_id) "
            + "VALUES (#{question}, #{answer}, #{userId}, #{nextReviewDate}, #{firstDate}, #{subjectId, jdbcType=BIGINT})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Card card);

    /**
     * 按 id 删卡。只给集成测试清理用，业务接口一期没有删卡需求。
     */
    @Delete("DELETE FROM card WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    /**
     * 删除卡
     */
    @Delete("DELETE FROM card WHERE id = #{id} and user_id = #{userId} ")
    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    /** 改卡内容：answer 传 null 即清空；nextReviewDate / subjectId 传 null 保持原值；带 user_id 防越权，不动 SM-2 状态与 first_date。 */
    @Update("UPDATE card SET question = #{question}, answer = #{answer, jdbcType=VARCHAR}, " +
            "next_review_date = COALESCE(#{nextReviewDate, jdbcType=DATE}, next_review_date), " +
            "subject_id = COALESCE(#{subjectId, jdbcType=BIGINT}, subject_id) " +
            "WHERE id = #{id} AND user_id = #{userId}")
    int updateContent(Card card);

    /**
     * 导出用：当前用户全部卡片 + 科目名（没有科目为 null）；按科目分组排序（未分类最后），组内按 id。
     */
    @Select("SELECT c.question, c.answer, s.name AS subjectName, c.next_review_date " +
            "FROM card c LEFT JOIN subject s ON s.id = c.subject_id " +
            "WHERE c.user_id = #{userId} " +
            "ORDER BY s.name IS NULL, s.name, c.id")
    List<ExportCardVO> selectForExport(@Param("userId") Long userId);

}
