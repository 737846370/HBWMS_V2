package cn.hbwms.core.account;

import cn.hbwms.core.account.Audit;
import cn.hbwms.core.account.UserAccount;
import java.util.*;
import org.apache.ibatis.annotations.Param;
public interface SystemMapper {
UserAccount user(@Param("username") String username);
List<UserAccount> users();
int insertUser(UserAccount row);
int password(@Param("username") String username,@Param("hash") String hash);
int audit(Audit row);
List<Audit> audits(@Param("start") int start,@Param("end") int end);
long auditCount();
}