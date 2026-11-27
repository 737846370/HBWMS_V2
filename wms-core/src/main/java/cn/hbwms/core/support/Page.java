package cn.hbwms.core.support;

import java.util.List;
public class Page<T> {
    private final List<T> rows;
    private final long total;
    private final int number;
    private final int size;
    public Page(List<T> rows,long total,int number,int size) {this.rows=rows;this.total=total;this.number=number;this.size=size;}
    public List<T> getRows(){return rows;}
    public long getTotal(){return total;}
    public int getNumber(){return number;}
    public int getPages(){return Math.max(1,(int)((total+size-1)/size));}
}