import httpx

# ===== 修改这里 =====
DEEPSEEK_API_KEY = "sk-a3e2a89e2913419f9ba72f7bbe423ec7"   # 替换为你从 platform.deepseek.com 获取的 Key
# ===================

DEEPSEEK_API_URL = "https://api.deepseek.com/v1/chat/completions"

def test_deepseek():
    headers = {
        "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
        "Content-Type": "application/json"
    }
    payload = {
        "model": "deepseek-chat",
        "messages": [
            {"role": "system", "content": "你是一个有用的助手。"},
            {"role": "user", "content": "请用一句话介绍你自己。"}
        ],
        "temperature": 0.7,
        "max_tokens": 100,
        "stream": False
    }

    print("正在测试 DeepSeek API 调用...")
    try:
        with httpx.Client(timeout=30) as client:
            response = client.post(DEEPSEEK_API_URL, headers=headers, json=payload)
            if response.status_code == 200:
                data = response.json()
                answer = data["choices"][0]["message"]["content"]
                print("✅ 调用成功！")
                print(f"回复: {answer}")
                print(f"Token 用量: {data.get('usage', {})}")
            else:
                print(f"❌ 调用失败，状态码: {response.status_code}")
                print(f"响应内容: {response.text}")
    except httpx.TimeoutException:
        print("❌ 请求超时，请检查网络或是否需要代理")
    except Exception as e:
        print(f"❌ 发生错误: {type(e).__name__} - {e}")

if __name__ == "__main__":
    # 确保安装了 httpx: pip install httpx
    test_deepseek()