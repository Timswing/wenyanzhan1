package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface PracticeSessionsMapper extends BaseMapper<PracticeSessions> {

    @Select("""
        <script>
        SELECT * FROM practice_sessions
        <where>
            <if test="userId != null">AND user_id = #{userId}</if>
            <if test="bankId != null">AND bank_id = #{bankId}</if>
            <if test="mode != null">AND mode = #{mode}</if>
            <if test="status != null">AND status = #{status}</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<PracticeSessions> selectPageWithCondition(Page<PracticeSessions> page,
                                                     @Param("userId") Long userId,
                                                     @Param("bankId") Long bankId,
                                                     @Param("mode") Integer mode,
                                                     @Param("status") Integer status);

    @Select("""
        <script>
        SELECT * FROM practice_sessions WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<PracticeSessions> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM practice_sessions WHERE user_id = #{userId}")
    List<PracticeSessions> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM practice_sessions WHERE bank_id = #{bankId}")
    List<PracticeSessions> selectByBankId(@Param("bankId") Long bankId);

    /**
     * 更新会话状态（交卷）
     */
    @Update("UPDATE practice_sessions SET status = #{status} WHERE id = #{id}")
    int updateStatusById(@Param("id") Long id, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM practice_sessions WHERE user_id = #{userId} AND status = #{status}")
    int countByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Integer status);

    /**
     * 根据用户ID软删除全部练习会话（status=2，用户注销时用）
     */
    @Update("UPDATE practice_sessions SET status = 2 WHERE user_id = #{userId}")
    int softDeleteByUserId(@Param("userId") Long userId);

    /**
     * 根据ID软删除练习会话（status=2）
     */
    @Update("UPDATE practice_sessions SET status = 2 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);

    /**
     * 批量插入练习会话
     */
    @Insert("""
        <script>
        INSERT INTO practice_sessions (user_id, bank_id, mode, config, status, started_at, submitted_at, created_at) VALUES
        <foreach collection="list" item="item" separator=",">(#{item.userId}, #{item.bankId}, #{item.mode}, #{item.config}, #{item.status}, #{item.startedAt}, #{item.submittedAt}, #{item.createdAt})</foreach>
        </script>
        """)
    int insertBatch(@Param("list") List<PracticeSessions> list);
}
