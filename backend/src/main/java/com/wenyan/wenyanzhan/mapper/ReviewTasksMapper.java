package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.ReviewTasks;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReviewTasksMapper extends BaseMapper<ReviewTasks> {

    @Select("""
        <script>
        SELECT * FROM review_tasks
        <where>
            <if test="userId != null">AND user_id = #{userId}</if>
            <if test="status != null">AND status = #{status}</if>
            <if test="objectType != null">AND object_type = #{objectType}</if>
        </where>
        ORDER BY due_at ASC
        </script>
        """)
    IPage<ReviewTasks> selectPageWithCondition(Page<ReviewTasks> page,
                                                @Param("userId") Long userId,
                                                @Param("status") Integer status,
                                                @Param("objectType") String objectType);

    @Select("""
        <script>
        SELECT * FROM review_tasks WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<ReviewTasks> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM review_tasks WHERE user_id = #{userId}")
    List<ReviewTasks> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM review_tasks WHERE user_id = #{userId} AND status = 0 " +
            "ORDER BY priority DESC, due_at ASC, id ASC")
    List<ReviewTasks> selectPendingByUserIdOrderByDueAt(@Param("userId") Long userId);

    @Select("SELECT * FROM review_tasks WHERE id = #{id} AND user_id = #{userId} FOR UPDATE")
    ReviewTasks selectByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM review_tasks WHERE user_id = #{userId} " +
            "AND object_type = #{objectType} AND object_id = #{objectId} AND status = 0")
    int countPendingByObject(@Param("userId") Long userId,
                             @Param("objectType") String objectType,
                             @Param("objectId") Long objectId);

    @Update("UPDATE review_tasks SET status = 1, completed_at = #{completedAt}, " +
            "request_id = #{requestId}, updated_at = #{completedAt} " +
            "WHERE id = #{id} AND user_id = #{userId} AND status = 0")
    int completeTask(@Param("id") Long id,
                     @Param("userId") Long userId,
                     @Param("completedAt") LocalDateTime completedAt,
                     @Param("requestId") String requestId);

    @Update("UPDATE review_tasks SET status = #{status} WHERE id = #{id}")
    int updateStatusById(@Param("id") Long id, @Param("status") Integer status);

    @Update("""
        <script>
        UPDATE review_tasks SET status = 2, updated_at = #{beforeTime}
        WHERE status = 0 AND due_at &lt; #{beforeTime}
        </script>
        """)
    int updateExpiredStatus(@Param("beforeTime") LocalDateTime beforeTime);

    @Select("SELECT COUNT(*) FROM review_tasks WHERE user_id = #{userId} AND status = #{status}")
    int countByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Integer status);

    @Select("""
        <script>
        SELECT COUNT(*) FROM review_tasks
        WHERE user_id = #{userId} AND status = 0 AND due_at &lt;= #{endOfDay}
        </script>
        """)
    int countDueByEndOfDay(@Param("userId") Long userId,
                           @Param("endOfDay") LocalDateTime endOfDay);

    @Delete("DELETE FROM review_tasks WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    @Update("UPDATE review_tasks SET status = 3 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);
}
