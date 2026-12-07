package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.Card;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CardMapper {
    @Select("select id, question, answer, user_id, next_review_date, first_date, review_interval, ease_factor, repetition, subject_id, tags\n" +
            "FROM card WHERE user_id = #{userId} AND next_review_date <= #{today}")
    List<Card> findDueCards(@Param("userId") Long userId, @Param("today") LocalDate today);


    @Update("  \n" +
            "  UPDATE card SET " +
            "repetition = #{repetition},review_interval = #{reviewInterval},ease_factor = #{easeFactor},next_review_date = #{nextReviewDate} " +
            "WHERE id = #{id} AND user_id = #{userId}")
    int updateReviewState(Card card);
}
