package com.easyarch.starlive.project.starliveuser;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
class ListNode {
    int val;
    ListNode next;
    ListNode() {}
    ListNode(int val) { this.val = val; }
    ListNode(int val, ListNode next) { this.val = val; this.next = next; }
}

@SpringBootTest
class StarliveUserApplicationTests {

    @Test
    void contextLoads() {
    }

}
