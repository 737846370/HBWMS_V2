package cn.hbwms.web.controller;

import cn.hbwms.core.support.BusinessException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;import org.slf4j.LoggerFactory;
@ControllerAdvice
public class ErrorAdvice {
    private static final Logger log=LoggerFactory.getLogger(ErrorAdvice.class);
    @ExceptionHandler(BusinessException.class)
    public ModelAndView business(BusinessException e){return page(e.getMessage(),400);}
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView duplicate(DataIntegrityViolationException e){log.warn("Data constraint conflict",e);return page("编码或用户名已存在、请求已处理，或数据不符合约束，请刷新核实。",409);}
    private ModelAndView page(String message,int status){ModelAndView v=new ModelAndView("error");v.addObject("message",message);v.setStatus(org.springframework.http.HttpStatus.valueOf(status));return v;}
}