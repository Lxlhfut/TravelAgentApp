import os

import httpx
import json
import re
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY")
AMAP_API_KEY = os.environ.get("AMAP_API_KEY")

if not DEEPSEEK_API_KEY:
    raise RuntimeError("环境变量 DEEPSEEK_API_KEY 未设置！")
if not AMAP_API_KEY:
    raise RuntimeError("环境变量 AMAP_API_KEY 未设置！")

DEEPSEEK_API_URL = "https://api.deepseek.com/v1/chat/completions"

app = FastAPI()


class TravelRequest(BaseModel):
    destination: str
    days: int
    date: str = ""
    preferences: str = ""
    budget: str = ""
    people: int = 1


async def call_deepseek_with_retry(messages, max_retries=3):
    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json"
    }
    payload = {
        "model": "deepseek-chat",
        "messages": messages,
        "temperature": 0.5,
        "max_tokens": 4000,
        "stream": False
    }
    async with httpx.AsyncClient(timeout=60.0) as client:
        for attempt in range(max_retries):
            try:
                resp = await client.post(DEEPSEEK_API_URL, headers=headers, json=payload)
                if resp.status_code == 200:
                    return resp.json()
                else:
                    if attempt < max_retries - 1:
                        await asyncio.sleep(2)
                    else:
                        raise HTTPException(status_code=502, detail=f"DeepSeek 失败: {resp.text}")
            except (httpx.TimeoutException, httpx.ConnectError) as e:
                if attempt < max_retries - 1:
                    await asyncio.sleep(2)
                else:
                    raise HTTPException(status_code=504, detail="DeepSeek 连接超时")
            except Exception as e:
                raise HTTPException(status_code=500, detail=str(e))


import asyncio


@app.post("/plan")
async def plan_trip(request: TravelRequest):
    async with httpx.AsyncClient() as client:
        amap_url = f"https://restapi.amap.com/v3/place/text?keywords=景点&city={request.destination}&key={AMAP_API_KEY}"
        resp = await client.get(amap_url)
        amap_data = resp.json()
    pois = amap_data.get("pois", [])
    if not pois:
        raise HTTPException(status_code=404, detail="未找到景点信息")
    poi_info_list = []
    for p in pois[:10]:
        loc = p.get("location", "0,0").split(",")
        lon, lat = (float(loc[0]), float(loc[1])) if len(loc) == 2 else (0.0, 0.0)
        poi_info_list.append({
            "name": p["name"],
            "address": p.get("address", ""),
            "longitude": lon,
            "latitude": lat
        })
    poi_text = "\n".join([f"{i + 1}. {p['name']}（地址：{p['address']}，坐标：{p['longitude']},{p['latitude']}）" for i, p in
                          enumerate(poi_info_list)])
    system_prompt = """你是一个资深旅游规划师。请根据用户提供的真实景点信息，生成一份结构化的行程计划。
你必须只返回一个严格的JSON对象，不要包含任何解释、注释或Markdown代码块标记。
输出格式如下：
{
  "days": [
    {
      "day": 1,
      "date": "YYYY-MM-DD",
      "items": [
        {
          "time": "上午",
          "type": "attraction",
          "title": "景点名",
          "description": "建议游玩时间和理由",
          "location": "地址",
          "longitude": 经度,
          "latitude": 纬度
        }
      ]
    }
  ]
}
每天的上、下午至少各安排一个景点，晚上可安排餐饮或休闲。景点必须从给出的列表中选取，坐标必须与列表一致。
餐饮、住宿建议可以使用常识推荐，坐标可留空或使用附近景点坐标。"""
    user_prompt = f"""目的地：{request.destination}
旅行天数：{request.days}天
出发日期：{request.date if request.date else "任意"}
偏好：{request.preferences if request.preferences else "无特殊要求"}
预算：{request.budget if request.budget else "不限"}
出行人数：{request.people}人
真实景点列表：
{poi_text}"""
    messages = [
        {"role": "system", "content": system_prompt},
        {"role": "user", "content": user_prompt}
    ]
    ds_data = await call_deepseek_with_retry(messages)
    if "choices" not in ds_data:
        raise HTTPException(status_code=500, detail="DeepSeek 返回异常")
    raw_text = ds_data["choices"][0]["message"]["content"]
    trip = None
    try:
        trip = json.loads(raw_text)
    except json.JSONDecodeError:
        match = re.search(r'```(?:json)?\s*([\s\S]*?)\s*```', raw_text)
        if match:
            try:
                trip = json.loads(match.group(1))
            except:
                pass
    if trip is None or "days" not in trip:
        return {"raw_text": raw_text, "days": [], "poi_list": poi_info_list}
    coord_map = {p["name"]: (p["longitude"], p["latitude"]) for p in poi_info_list}
    for day in trip.get("days", []):
        for item in day.get("items", []):
            if item.get("longitude") == 0 and item.get("latitude") == 0:
                for name, (lon, lat) in coord_map.items():
                    if name in item.get("title", ""):
                        item["longitude"] = lon
                        item["latitude"] = lat
                        break
    return {"days": trip["days"], "raw_text": raw_text, "poi_list": poi_info_list}


@app.get("/hotels")
async def get_hotels(city: str):
    """根据城市搜索酒店（高德POI）"""
    async with httpx.AsyncClient() as client:
        url = f"https://restapi.amap.com/v3/place/text?keywords=酒店&city={city}&key={AMAP_API_KEY}"
        resp = await client.get(url)
        data = resp.json()
    hotels = []
    for p in data.get("pois", [])[:10]:
        hotels.append({
            "name": p.get("name"),
            "address": p.get("address", ""),
            "location": p.get("location", "0,0")
        })
    return {"hotels": hotels}


# ---------- 天气预报 ----------


@app.get("/weather")
async def get_weather(city: str):
    async with httpx.AsyncClient() as client:
        dist_url = f"https://restapi.amap.com/v3/config/district?keywords={city}&subdistrict=0&key={AMAP_API_KEY}"
        try:
            dist_resp = await client.get(dist_url)
            dist_data = dist_resp.json()
            adcode = dist_data["districts"][0]["adcode"]
        except:
            raise HTTPException(status_code=502, detail="获取城市编码失败")
        weather_url = f"https://restapi.amap.com/v3/weather/weatherInfo?city={adcode}&key={AMAP_API_KEY}&extensions=all"
        try:
            weather_resp = await client.get(weather_url)
            weather_data = weather_resp.json()
            if weather_data["status"] == "0":
                raise HTTPException(status_code=404, detail="天气数据获取失败")
            forecasts = weather_data["forecasts"][0]["casts"]
            result = []
            for f in forecasts:
                result.append({
                    "date": f["date"],
                    "week": f["week"],
                    "dayweather": f["dayweather"],
                    "nightweather": f["nightweather"],
                    "daytemp": f["daytemp"],
                    "nighttemp": f["nighttemp"],
                    "daywind": f["daywind"],
                    "nightwind": f["nightwind"],
                    "daypower": f["daypower"],
                    "nightpower": f["nightpower"]
                })
            return {"city": city, "forecasts": result}
        except Exception as e:
            raise HTTPException(status_code=500, detail=str(e))
