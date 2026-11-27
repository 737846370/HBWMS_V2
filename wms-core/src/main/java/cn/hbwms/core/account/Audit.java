package cn.hbwms.core.account;

public class Audit {
    private String id;
    private String actor;
    private String action;
    private String reference;
    private String detail;
    private java.util.Date createdAt;
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public java.util.Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.util.Date createdAt) { this.createdAt = createdAt; }
}