package cn.hbwms.core.account;

import cn.hbwms.core.account.SystemMapper;
import cn.hbwms.core.account.Audit;
import cn.hbwms.core.support.Ids;
import org.springframework.stereotype.Service;
@Service
public class AuditService {
    private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(AuditService.class);
    private final SystemMapper mapper;
    public AuditService(SystemMapper mapper){this.mapper=mapper;}
    public void record(String actor,String action,String reference,String detail){
        Audit row=new Audit(); row.setId(Ids.next());row.setActor(actor);row.setAction(action);row.setReference(reference);row.setDetail(detail);mapper.audit(row);
        log.info("business_audit actor={} action={} reference={}",actor,action,reference);
    }
}