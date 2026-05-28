package com.example.travelagent.model;

import java.util.List;

public class TripPlan {
    public List<DayPlan> days;
    public String rawText;   // 备用的纯文本，当JSON解析失败时使用
}