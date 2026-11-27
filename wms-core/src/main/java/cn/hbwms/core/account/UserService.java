package cn.hbwms.core.account;

import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.account.UserAccount;
import cn.hbwms.core.support.*;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;
@Service
public class UserService {
    private final SystemMapper mapper;private final PasswordEncoder encoder;private final AuditService audit;
    public UserService(SystemMapper mapper,PasswordEncoder encoder,AuditService audit){this.mapper=mapper;this.encoder=encoder;this.audit=audit;}
    @Transactional
    public void create(String username,String name,String password,String role,String actor){
        if(username==null || !username.matches("[A-Za-z0-9_]{3,30}"))throw new BusinessException("用户名须为3～30位字母、数字或下划线");
        if(name==null || name.trim().isEmpty() || name.length()>40)throw new BusinessException("显示名称须为1～40字");
        validatePassword(password);if(!Arrays.asList("ADMIN","OPERATOR","VIEWER").contains(role))throw new BusinessException("角色无效");
        UserAccount u=new UserAccount();u.setId(Ids.next());u.setUsername(username);u.setDisplayName(name);u.setRole(role);u.setPasswordHash(encoder.encode(password));mapper.insertUser(u);audit.record(actor,"新增用户",username,role);
    }
    @Transactional
    public void changePassword(String username,String oldPassword,String password){
        UserAccount u=mapper.user(username);if(u==null || !encoder.matches(oldPassword,u.getPasswordHash()))throw new BusinessException("原密码不正确");
        validatePassword(password);mapper.password(username,encoder.encode(password));audit.record(username,"修改密码",username,"用户主动修改密码");
    }
    private void validatePassword(String password){if(password==null || password.length()<10 || password.length()>72)throw new BusinessException("密码长度须为10～72位");}
}