package com.wenyan.wenyanzhan.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface MaintenanceMapper {

    @Update("""
        <script>
        UPDATE report_shares SET revoked_at = #{now}
        WHERE revoked_at IS NULL AND expires_at IS NOT NULL AND expires_at &lt;= #{now}
        </script>
        """)
    int revokeExpiredReportShares(@Param("now") LocalDateTime now);
}
