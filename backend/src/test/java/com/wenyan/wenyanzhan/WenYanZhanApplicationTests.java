package com.wenyan.wenyanzhan;

import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.mapper.UsersMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class WenYanZhanApplicationTests {

    @Autowired
    private UsersMapper usersMapper;

    /**
     * 简单的只读测试：调用 mapper 接口查询数据库，不进行任何写入操作
     */
    @Test
    void testSelectUsers() {
        // 查询全部用户（仅查询，不写入）
        List<Users> users = usersMapper.selectList(null);
        users.forEach(u -> System.out.println(
                "id=" + u.getId() +
                ", name=" + u.getStudentName() +
                ", number=" + u.getStudentNumber() +
                ", role=" + u.getRole()));
        System.out.println("共查询到 " + users.size() + " 条用户记录");
    }
}
