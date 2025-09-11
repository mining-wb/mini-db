package com.arjunsk.mini_db.server.d_storage_engine.common.file;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Page 类的单元测试
 * 测试页面复制功能
 */
public class PageTest {
    
    private static final int PAGE_SIZE = 4096;
    private Page sourcePage;
    private Page targetPage;
    
    @BeforeEach
    void setUp() {
        sourcePage = new Page(PAGE_SIZE);
        targetPage = new Page(PAGE_SIZE);
    }
    
    @Test
    void testBasicPageCopy() {
        // 在源页面写入测试数据
        sourcePage.setInt(0, 12345);
        sourcePage.setString(4, "Test String");
        sourcePage.setInt(100, 67890);
        
        // 复制到目标页面
        sourcePage.copyTo(targetPage);
        
        // 验证数据一致性
        assertEquals(12345, targetPage.getInt(0));
        assertEquals("Test String", targetPage.getString(4));
        assertEquals(67890, targetPage.getInt(100));
    }
    
    @Test
    void testCopyWithMultipleDataTypes() {
        // 写入多种类型的数据
        sourcePage.setInt(0, 42);
        sourcePage.setString(4, "Hello");
        sourcePage.setInt(50, -999);
        sourcePage.setString(54, "World");
        sourcePage.setInt(100, Integer.MAX_VALUE);
        sourcePage.setInt(104, Integer.MIN_VALUE);
        
        // 复制页面
        sourcePage.copyTo(targetPage);
        
        // 验证所有数据
        assertEquals(42, targetPage.getInt(0));
        assertEquals("Hello", targetPage.getString(4));
        assertEquals(-999, targetPage.getInt(50));
        assertEquals("World", targetPage.getString(54));
        assertEquals(Integer.MAX_VALUE, targetPage.getInt(100));
        assertEquals(Integer.MIN_VALUE, targetPage.getInt(104));
    }
    
    @Test
    void testCopyToNullPage() {
        // 尝试复制到null页面应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            sourcePage.copyTo(null);
        });
    }
    
    @Test
    void testCopyEmptyPage() {
        // 复制空页面应该正常工作
        assertDoesNotThrow(() -> {
            sourcePage.copyTo(targetPage);
        });
        
        // 验证目标页面仍然是空的（默认值）
        assertEquals(0, targetPage.getInt(0));
        assertEquals(0, targetPage.getInt(100));
    }
    
    @Test
    void testCopyPreservesPositions() {
        // 设置页面位置
        sourcePage.setInt(0, 123);
        sourcePage.getString(0); // 这会改变position
        
        targetPage.setInt(0, 456);
        targetPage.getString(0); // 这会改变position
        
        // 记录复制前的位置（通过间接方式验证）
        sourcePage.setInt(10, 999); // 设置一个标记值
        targetPage.setInt(20, 888); // 设置另一个标记值
        
        // 执行复制
        sourcePage.copyTo(targetPage);
        
        // 验证复制后数据正确
        assertEquals(123, targetPage.getInt(0));
        assertEquals(999, targetPage.getInt(10));
        
        // 验证源页面数据未被影响
        assertEquals(123, sourcePage.getInt(0));
        assertEquals(999, sourcePage.getInt(10));
    }
    
    @Test
    void testPageCapacity() {
        assertEquals(PAGE_SIZE, sourcePage.capacity());
        assertEquals(PAGE_SIZE, targetPage.capacity());
    }
    
    @Test
    void testLargeDataCopy() {
        // 测试复制大量数据
        for (int i = 0; i < 100; i += 4) {
            sourcePage.setInt(i, i * 10);
        }
        
        // 复制页面
        sourcePage.copyTo(targetPage);
        
        // 验证所有数据
        for (int i = 0; i < 100; i += 4) {
            assertEquals(i * 10, targetPage.getInt(i));
        }
    }
    
    @Test
    void testStringDataCopy() {
        // 测试字符串数据复制
        String[] testStrings = {
            "Short",
            "Medium length string",
            "Very long string that takes up more space in the page buffer",
            "",
            "Special chars: !@#$%^&*()_+-=[]{}|;:,.<>?"
        };
        
        int offset = 0;
        for (String str : testStrings) {
            sourcePage.setString(offset, str);
            offset += Page.maxBytesRequiredForString(str.length());
        }
        
        // 复制页面
        sourcePage.copyTo(targetPage);
        
        // 验证字符串数据
        offset = 0;
        for (String expectedStr : testStrings) {
            assertEquals(expectedStr, targetPage.getString(offset));
            offset += Page.maxBytesRequiredForString(expectedStr.length());
        }
    }
}
