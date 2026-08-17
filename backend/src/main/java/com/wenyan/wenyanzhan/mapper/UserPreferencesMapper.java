package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.UserPreferences;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserPreferencesMapper extends BaseMapper<UserPreferences> {

    @Select("""
            <script>
            SELECT * FROM user_preferences
            <where>
                <if test="userId != null">AND user_id = #{userId}</if>
                <if test="theme != null and theme != ''">AND theme = #{theme}</if>
            </where>
            ORDER BY id DESC
            </script>
            """)
    IPage<UserPreferences> selectPageWithCondition(Page<UserPreferences> page,
                                                    @Param("userId") Long userId,
                                                    @Param("theme") String theme);

    @Select("""
            <script>
            SELECT * FROM user_preferences WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<UserPreferences> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM user_preferences WHERE user_id = #{userId}")
    UserPreferences selectByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID删除偏好（用户注销时用）
     */
    @Delete("DELETE FROM user_preferences WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);
}
