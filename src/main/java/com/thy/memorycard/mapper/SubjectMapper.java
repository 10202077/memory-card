package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.Subject;
import com.thy.memorycard.vo.SubjectVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SubjectMapper {

    /** 列表：公共科目（user_id = 0）+ 自己的；公共在前、各自 id 升序；isPublic 由 user_id = 0 推出。 */
    @Select("SELECT id, name, (user_id = 0) AS isPublic FROM subject "
            + "WHERE user_id = 0 OR user_id = #{userId} "
            + "ORDER BY (user_id != 0), id")
    List<SubjectVO> listVisible(@Param("userId") Long userId);

    /**
     * 重名计数：同名且（自己的 或 公共的）。
     * 新增时 excludeId 传 0（没有 id 为 0 的科目，等于不排除）；改名时传自身 id 排除自己。
     */
    @Select("SELECT COUNT(*) FROM subject WHERE name = #{name} "
            + "AND (user_id = #{userId} OR user_id = 0) AND id != #{excludeId}")
    int countName(@Param("userId") Long userId, @Param("name") String name, @Param("excludeId") Long excludeId);

    /** 新增：回填自增 id。 */
    @Insert("INSERT INTO subject (name, user_id) VALUES (#{name}, #{userId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Subject subject);

    /** 按 id + 归属查自己的科目（公共/别人的/不存在 → null）。 */
    @Select("SELECT id, name, user_id FROM subject WHERE id = #{id} AND user_id = #{userId}")
    Subject selectOwnedById(@Param("id") Long id, @Param("userId") Long userId);

    /** 我可用科目：自己的或公共的（user_id = 0）；不存在/不可用 → null。 */
    @Select("SELECT id, name, user_id FROM subject WHERE id = #{id} AND (user_id = #{userId} OR user_id = 0)")
    Subject selectUsableById(@Param("id") Long id, @Param("userId") Long userId);

    /** 改名：带 user_id 归属约束，rows = 0 表示不是自己的（或不存在）。 */
    @Update("UPDATE subject SET name = #{name} WHERE id = #{id} AND user_id = #{userId}")
    int updateName(@Param("id") Long id, @Param("userId") Long userId, @Param("name") String name);

    /** 删除某科目时：把该用户挂在该科目下的卡片置为未分类（subject_id = NULL）。 */
    @Update("UPDATE card SET subject_id = NULL WHERE subject_id = #{id} AND user_id = #{userId}")
    int clearCardSubject(@Param("id") Long id, @Param("userId") Long userId);

    /** 删除：带 user_id 归属约束。 */
    @Delete("DELETE FROM subject WHERE id = #{id} AND user_id = #{userId}")
    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
