package cn.hbwms.web.config;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import cn.hbwms.core.support.Ids;
import javax.sql.DataSource;
import java.sql.*;import java.nio.charset.StandardCharsets;import java.util.*;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
@Component("schemaInitializer")
public class SchemaInitializer implements InitializingBean {
    private static final Logger log=LoggerFactory.getLogger(SchemaInitializer.class);
    private final DataSource ds;
    @Value("${app.db.initialize:true}") private boolean initialize;
    @Value("${app.db.seed-demo:false}") private boolean demo;
    @Value("${app.bootstrap.admin-password}") private String password;
    public SchemaInitializer(DataSource ds){this.ds=ds;}
    @Override public void afterPropertiesSet() throws Exception {
        JdbcTemplate jdbc=new JdbcTemplate(ds);
        Connection connection=DataSourceUtils.getConnection(ds);
        Set<String> tables=new HashSet<>(),indexes=new HashSet<>();
        try {
            DatabaseMetaData md=connection.getMetaData();String schema=md.getUserName().toUpperCase(Locale.ROOT);
            try(ResultSet rs=md.getTables(null,schema,"HBW2_%",new String[]{"TABLE"})){while(rs.next())tables.add(rs.getString("TABLE_NAME"));}
            for(String table:tables)try(ResultSet rs=md.getIndexInfo(null,schema,table,false,false)){while(rs.next())indexes.add(rs.getString("INDEX_NAME"));}
        } finally {DataSourceUtils.releaseConnection(connection,ds);}
        if(initialize){
            String script;
            try(java.io.InputStream in=new ClassPathResource("db/schema-oracle11g.sql").getInputStream()){script=StreamUtils.copyToString(in,StandardCharsets.UTF_8);}
            for(String statement:script.split(";")){
                String sql=statement.trim();if(sql.isEmpty())continue;
                String[] parts=sql.split("\\s+");String name=parts[2].toUpperCase(Locale.ROOT);
                boolean table="TABLE".equalsIgnoreCase(parts[1]);
                if((table?tables:indexes).contains(name))continue;
                jdbc.execute(sql);log.info("Created application object {}",name);
            }
        }
        // 只在没有任何用户时引导管理员；重启不会重置已修改的密码。
        if(jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_USER",Long.class)==0){
            if(password.length()<10 || password.length()>72)throw new IllegalStateException("管理员初始密码长度须为10～72位");
            jdbc.update("INSERT INTO HBW2_USER(id,username,display_name,password_hash,role,enabled,created_at) VALUES(?,?,?,?,?,1,CURRENT_TIMESTAMP)",Ids.next(),"admin","系统管理员",new BCryptPasswordEncoder().encode(password),"ADMIN");
        }
        if(demo){
            seedDemoUser(jdbc,"operator","演示操作员","Operator@123456","OPERATOR");
            seedDemoUser(jdbc,"viewer","演示只读用户","Viewer@123456","VIEWER");
        }
        new org.springframework.transaction.support.TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(ds)).executeWithoutResult(status -> {
            cn.hbwms.web.access.AccessBootstrap.seed(jdbc);
            cn.hbwms.core.theme.ThemeStore.initialize(jdbc);
        });
        log.info("HBWMS schema ready");
    }
    private void seedDemoUser(JdbcTemplate jdbc,String username,String name,String password,String role){
        if(jdbc.queryForObject("SELECT COUNT(*) FROM HBW2_USER WHERE username=?",Long.class,username)==0){
            jdbc.update("INSERT INTO HBW2_USER(id,username,display_name,password_hash,role,enabled,created_at) VALUES(?,?,?,?,?,1,CURRENT_TIMESTAMP)",Ids.next(),username,name,new BCryptPasswordEncoder().encode(password),role);
        }
    }

}