import requests
import json

# 测试后端API的Python脚本
test_keywords = [
    "印刷体",
    "书法体",
    "道教文化",
    "卫生间",
    "金顶聚缘终点"
]

base_url = "http://localhost:8082/api/qa"

print("开始测试后端API响应...")
print("=" * 50)

for keyword in test_keywords:
    print(f"\n测试关键词: {keyword}")
    
    try:
        response = requests.post(base_url, json={"question": keyword})
        
        if response.status_code == 200:
            data = response.json()
            print(f"响应状态: 成功")
            print(f"返回结果数量: {len(data)}")
            print(f"返回数据: {json.dumps(data, ensure_ascii=False, indent=2)}")
        else:
            print(f"响应状态: 失败 ({response.status_code})")
            print(f"错误信息: {response.text}")
    except Exception as e:
        print(f"测试失败: {str(e)}")

# 测试list all endpoint
print("\n" + "=" * 50)
print("测试 /api/list 端点...")
try:
    response = requests.get("http://localhost:8082/api/list")
    if response.status_code == 200:
        data = response.json()
        print(f"响应状态: 成功")
        print(f"总记录数: {len(data)}")
        print(f"前3条记录: {json.dumps(data[:3], ensure_ascii=False, indent=2)}")
    else:
        print(f"响应状态: 失败 ({response.status_code})")
        print(f"错误信息: {response.text}")
except Exception as e:
    print(f"测试失败: {str(e)}")

print("\n测试完成!")