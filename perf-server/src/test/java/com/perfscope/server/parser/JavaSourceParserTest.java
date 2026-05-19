package com.perfscope.server.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JavaSourceParserTest {

    private final JavaSourceParser parser = new JavaSourceParser();

    @Test
    void testSpringController() {
        String source = """
            package com.example.controller;

            import org.springframework.web.bind.annotation.*;

            @RestController
            @RequestMapping("/api")
            public class OrderController {
                private OrderService orderService;

                @GetMapping("/orders")
                public List<Order> getOrders() {
                    return orderService.findAll();
                }

                @PostMapping("/orders")
                public Order createOrder(@RequestBody OrderDTO dto) {
                    return orderService.create(dto);
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals("com.example.controller", structure.getPackageName());
        assertEquals("OrderController", structure.getClassName());
        assertEquals("controller", structure.getLayer());
        assertEquals("class", structure.getClassType());
        assertFalse(structure.isDegraded());

        assertEquals(2, structure.getAnnotations().size());
        assertEquals("RestController", structure.getAnnotations().get(0).getName());
        assertEquals("RequestMapping", structure.getAnnotations().get(1).getName());

        assertEquals(2, structure.getMethods().size());

        MethodInfo getOrders = structure.getMethods().get(0);
        assertEquals("getOrders", getOrders.getName());
        assertEquals("List<Order>", getOrders.getReturnType());
        assertTrue(getOrders.getModifiers().contains("public"));
        assertEquals(1, getOrders.getAnnotations().size());
        assertEquals("GetMapping", getOrders.getAnnotations().get(0).getName());

        MethodInfo createOrder = structure.getMethods().get(1);
        assertEquals("createOrder", createOrder.getName());
        assertEquals(1, createOrder.getParameters().size());
        assertEquals("dto", createOrder.getParameters().get(0).getName());
        assertEquals("OrderDTO", createOrder.getParameters().get(0).getType());

        assertEquals(1, structure.getFields().size());
        assertEquals("orderService", structure.getFields().get(0).getName());
    }

    @Test
    void testServiceWithSQL() {
        String source = """
            package com.example.service;

            import org.springframework.stereotype.Service;

            @Service
            public class OrderService {
                public List<Order> findByStatus(String status) {
                    String sql = "SELECT * FROM orders WHERE status = '" + status + "'";
                    return jdbcTemplate.queryForList(sql);
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals("service", structure.getLayer());
        assertFalse(structure.getSqlStatements().isEmpty());

        SqlInfo sql = structure.getSqlStatements().get(0);
        assertNotNull(sql.getSqlText());
        assertTrue(sql.getSqlText().toUpperCase().contains("SELECT"));
        assertTrue(sql.isParameterized());
    }

    @Test
    void testGenerics() {
        String source = """
            package com.example.util;

            public class Sorter {
                public <T extends Comparable<T>> List<T> sort(List<T> list) {
                    return list;
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(1, structure.getMethods().size());
        assertEquals("sort", structure.getMethods().get(0).getName());
        assertEquals("List<T>", structure.getMethods().get(0).getReturnType());
        assertEquals(1, structure.getMethods().get(0).getParameters().size());
        assertEquals("list", structure.getMethods().get(0).getParameters().get(0).getName());
        assertEquals("List<T>", structure.getMethods().get(0).getParameters().get(0).getType());
    }

    @Test
    void testInnerClass() {
        String source = """
            package com.example;

            public class Outer {
                private int x;

                public void outerMethod() {
                    x = 1;
                }

                public class Inner {
                    public void innerMethod() {
                        x = 2;
                    }
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        // Methods from both outer and inner class are extracted (best-effort ownership)
        assertTrue(structure.getMethods().size() >= 2);
    }

    @Test
    void testLambda() {
        String source = """
            package com.example;

            import java.util.List;

            public class Processor {
                public List<String> process(List<String> list) {
                    return list.stream()
                        .map(x -> x.toUpperCase())
                        .filter(s -> !s.isEmpty())
                        .toList();
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        // Lambda arrows should not be treated as method declarations
        assertEquals(1, structure.getMethods().size());
        assertEquals("process", structure.getMethods().get(0).getName());
    }

    @Test
    void testEnum() {
        String source = """
            package com.example;

            public enum Status {
                ACTIVE("active"),
                INACTIVE("inactive");

                private final String label;

                Status(String label) {
                    this.label = label;
                }

                public String getLabel() {
                    return label;
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals("Status", structure.getClassName());
        assertEquals("enum", structure.getClassType());
        assertFalse(structure.getMethods().isEmpty());
    }

    @Test
    void testMultiLineAnnotation() {
        String source = """
            package com.example;

            import org.springframework.cache.annotation.Cacheable;

            public class CacheService {
                @Cacheable(key = "#id", unless = "#result == null")
                public Object findById(Long id) {
                    return null;
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(1, structure.getMethods().size());

        MethodInfo method = structure.getMethods().get(0);
        assertEquals("findById", method.getName());
        assertFalse(method.getAnnotations().isEmpty());
        AnnotationInfo cacheable = method.getAnnotations().get(0);
        assertEquals("Cacheable", cacheable.getName());
        assertEquals("#id", cacheable.getParameters().get("key"));
        assertEquals("#result == null", cacheable.getParameters().get("unless"));
    }

    @Test
    void testTextBlock() {
        String source = """
            package com.example;

            public class QueryBuilder {
                public String buildQuery() {
                    String sql = \"\"\"
                        SELECT id, name
                        FROM users
                        WHERE active = true
                        \"\"\";
                    return sql;
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(1, structure.getMethods().size());
    }

    @Test
    void testDegradedModeOver200KB() {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example;\n\n");
        sb.append("import java.util.List;\n\n");
        sb.append("@RestController\n");
        sb.append("public class HugeController {\n");
        // Fill with comments to exceed 200KB
        while (sb.length() <= ParserConfig.MAX_FILE_SIZE) {
            sb.append("    // This is a very long comment line to increase file size without adding meaningful code\n");
        }
        sb.append("}\n");

        CodeStructure structure = parser.parse(sb.toString());
        assertNotNull(structure);
        assertTrue(structure.isDegraded());
        assertEquals("com.example", structure.getPackageName());
        assertEquals("HugeController", structure.getClassName());
        assertEquals("controller", structure.getLayer());
        assertTrue(structure.getMethods().isEmpty());
        assertTrue(structure.getFields().isEmpty());
    }

    @Test
    void testMalformedSourceReturnsNull() {
        String source = "this is not valid Java { } ( ) @ # $ %";
        CodeStructure structure = parser.parse(source);
        assertNull(structure);
    }

    @Test
    void testNullSource() {
        assertNull(parser.parse(null));
    }

    @Test
    void testBlankSource() {
        assertNull(parser.parse(""));
        assertNull(parser.parse("   \n\t  "));
    }

    @Test
    void testConstructorDetection() {
        String source = """
            package com.example;

            public class Person {
                private String name;

                public Person(String name) {
                    this.name = name;
                }

                public String getName() {
                    return name;
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(2, structure.getMethods().size());

        MethodInfo ctor = structure.getMethods().stream()
            .filter(MethodInfo::isConstructor)
            .findFirst()
            .orElse(null);
        assertNotNull(ctor);
        assertEquals("Person", ctor.getName());
        assertEquals("", ctor.getReturnType());

        MethodInfo getter = structure.getMethods().stream()
            .filter(m -> !m.isConstructor())
            .findFirst()
            .orElse(null);
        assertNotNull(getter);
        assertEquals("getName", getter.getName());
        assertEquals("String", getter.getReturnType());
    }

    @Test
    void testLayerInference() {
        // Controller via class name
        String controller = "package com.example; public class UserController {}";
        assertEquals("controller", parser.parse(controller).getLayer());

        // Service via package
        String service = "package com.example.service; public class UserService {}";
        assertEquals("service", parser.parse(service).getLayer());

        // DAO via class name
        String dao = "package com.example; public class UserDao {}";
        assertEquals("dao", parser.parse(dao).getLayer());

        // Entity via package
        String entity = "package com.example.entity; public class User {}";
        assertEquals("entity", parser.parse(entity).getLayer());

        // Util via class name
        String util = "package com.example; public class StringUtil {}";
        assertEquals("util", parser.parse(util).getLayer());

        // Config via class name
        String config = "package com.example; public class AppConfig {}";
        assertEquals("config", parser.parse(config).getLayer());
    }

    @Test
    void testSqlAnnotationExtraction() {
        String source = """
            package com.example.dao;

            public interface UserDao {
                @Select("SELECT * FROM users WHERE id = #{id}")
                User findById(Long id);

                @Insert("INSERT INTO users (name) VALUES (#{name})")
                void insert(User user);

                @Update("UPDATE users SET name = #{name} WHERE id = #{id}")
                void update(User user);

                @Delete("DELETE FROM users WHERE id = #{id}")
                void delete(Long id);
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(4, structure.getSqlStatements().size());

        SqlInfo select = structure.getSqlStatements().stream()
            .filter(s -> s.getSqlType().equals("select"))
            .findFirst().orElse(null);
        assertNotNull(select);
        assertTrue(select.getTableNames().contains("users"));
        assertTrue(select.isParameterized());
    }

    @Test
    void testInterfaceParsing() {
        String source = """
            package com.example;

            public interface Calculator {
                int add(int a, int b);
                int subtract(int a, int b);
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals("interface", structure.getClassType());
        assertEquals("Calculator", structure.getClassName());
        assertEquals(2, structure.getMethods().size());
    }

    @Test
    void testStaticMethod() {
        String source = """
            package com.example;

            public class Helper {
                public static String format(String input) {
                    return input.trim();
                }
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(1, structure.getMethods().size());
        assertTrue(structure.getMethods().get(0).getModifiers().contains("static"));
    }

    @Test
    void testFieldAnnotations() {
        String source = """
            package com.example;

            import org.springframework.beans.factory.annotation.Autowired;

            public class Service {
                @Autowired
                private UserDao userDao;
            }
            """;

        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals(1, structure.getFields().size());
        assertEquals("userDao", structure.getFields().get(0).getName());
        assertFalse(structure.getFields().get(0).getAnnotations().isEmpty());
        assertEquals("Autowired", structure.getFields().get(0).getAnnotations().get(0).getName());
    }
}
