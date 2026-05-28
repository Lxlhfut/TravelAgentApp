package com.example.travelagent.model;

import java.util.List;

public class DayPlan {
    public int day;
    public String date;
    public List<Item> items;

    public static class Item {
        public String time;       // 上午/下午/晚上
        public String type;       // attraction/food/hotel/transport
        public String title;
        public String description;
        public String location;
        public double longitude;
        public double latitude;
    }
}