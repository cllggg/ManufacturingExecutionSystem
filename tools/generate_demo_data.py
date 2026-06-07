#!/usr/bin/env python3
"""
MES系统 - 完整业务演示数据生成器
创建真实制造数据，模拟生产流程，验证系统功能
"""
import requests
import sys
import random
from datetime import datetime, timedelta

BASE = "http://localhost:8080/api/v1"
HEADERS = {}

def login():
    resp = requests.post(f"{BASE}/auth/login", json={"username": "admin", "password": "admin123"})
    if resp.status_code == 200:
        data = resp.json()["data"]
        HEADERS["Authorization"] = f"Bearer {data['token']}"
        print(f"✓ 登录成功: {data['username']} ({data['roleCode']})")
        return True
    print(f"✗ 登录失败: {resp.status_code} {resp.text}")
    return False

def api_get(path, params=None):
    resp = requests.get(f"{BASE}{path}", headers=HEADERS, params=params)
    if resp.status_code == 200:
        return resp.json()["data"]
    print(f"  GET {path} failed: {resp.status_code} {resp.text[:200]}")
    return None

def api_post(path, body):
    resp = requests.post(f"{BASE}{path}", headers=HEADERS, json=body)
    if resp.status_code == 200:
        j = resp.json()
        return j.get("data", {"code": j.get("code"), "message": j.get("message")})
    print(f"  POST {path} failed: {resp.status_code} {resp.text[:300]}")
    return None

def api_put(path, body):
    resp = requests.put(f"{BASE}{path}", headers=HEADERS, json=body or {})
    if resp.status_code == 200:
        j = resp.json()
        return j.get("data", {"code": j.get("code"), "message": j.get("message")})
    print(f"  PUT {path} failed: {resp.status_code} {resp.text[:200]}")
    return None

def green(s): return f"\033[32m{s}\033[0m"
def red(s): return f"\033[31m{s}\033[0m"
def ok(s): print(f"  {green('✓')} {s}")
def fail(s): print(f"  {red('✗')} {s}")
def format_time(dt): return dt.strftime("%Y-%m-%dT%H:%M:%S")


# ============ 阶段1: 创建基础主数据 ============
def create_master_data():
    print("\n" + "="*60)
    print("阶段1: 创建基础主数据")
    print("="*60)

    # 1.1 工序
    print("\n1.1 创建工序...")
    existing_ops = api_get("/master-data/operations?pageSize=50")
    op_codes = {r["code"]: r["id"] for r in (existing_ops.get("records", []) if isinstance(existing_ops, dict) else ([existing_ops] if isinstance(existing_ops, list) else []))}
    if isinstance(existing_ops, dict) and "records" in existing_ops:
        op_codes = {r["code"]: r["id"] for r in existing_ops["records"]}
    elif isinstance(existing_ops, list):
        op_codes = {r["code"]: r["id"] for r in existing_ops}
    else:
        op_codes = {}

    ops_map = {}
    for op in [
        ("OP-SMT-001", "SMT贴片", "将电子元器件贴装到PCB上", 2.5),
        ("OP-REFLOW-001", "回流焊", "回流焊接工艺", 8.0),
        ("OP-AOI-001", "AOI检测", "自动光学检测", 1.5),
        ("OP-ICT-001", "ICT测试", "在线测试", 2.0),
        ("OP-ASSY-001", "组装", "产品组装", 5.0),
        ("OP-BURNIN-001", "老化测试", "高温老化测试", 120.0),
        ("OP-PACK-001", "包装", "成品包装", 1.0),
    ]:
        code, name, desc, std_time = op
        if code in op_codes:
            ops_map[code] = op_codes[code]
            ok(f"{name} (已存在)")
        else:
            api_post("/master-data/operations", {
                "code": code, "name": name, "description": desc,
                "standardTime": std_time, "status": "active"
            })
            ops = api_get("/master-data/operations?pageSize=50")
            if ops and isinstance(ops, dict) and "records" in ops:
                for r in ops["records"]:
                    if r["code"] == code:
                        ops_map[code] = r["id"]
                        break
            ok(f"{name}")

    # 1.2 产品
    print("\n1.2 创建产品...")
    existing_prods = api_get("/master-data/products?pageSize=50")
    if existing_prods and isinstance(existing_prods, dict) and "records" in existing_prods:
        prod_codes = {r["code"]: r["id"] for r in existing_prods["records"]}
    else:
        prod_codes = {}

    prods_map = {}
    for prod in [
        ("PROD-SMB-001", "智能手机主板 V3.2", "comp", "手机核心主板", "pcs"),
        ("PROD-DISPLAY-001", "LCD显示模组 A6", "comp", "液晶显示模组", "pcs"),
        ("PROD-BAT-001", "锂电池组 5000mAh", "comp", "锂电池组", "pcs"),
    ]:
        code, name, category, desc, unit = prod
        if code in prod_codes:
            prods_map[code] = prod_codes[code]
            ok(f"{name} (已存在)")
        else:
            api_post("/master-data/products", {
                "code": code, "name": name, "category": category,
                "description": desc, "unit": unit, "status": "active"
            })
            prods = api_get("/master-data/products?pageSize=50")
            if prods and isinstance(prods, dict) and "records" in prods:
                for r in prods["records"]:
                    if r["code"] == code:
                        prods_map[code] = r["id"]
                        break
            ok(f"{name}")

    # 1.3 工艺路线
    print("\n1.3 创建工艺路线...")
    existing_routings = api_get("/master-data/routings?pageSize=50")
    if existing_routings and isinstance(existing_routings, dict) and "records" in existing_routings:
        routing_codes = {r["code"]: r["id"] for r in existing_routings["records"]}
    else:
        routing_codes = {}

    routing_map = {}
    rt_code = "RT-MB-FULL"
    if rt_code in routing_codes:
        routing_map[rt_code] = routing_codes[rt_code]
        ok(f"智能手机主板工艺路线 (已存在)")
    else:
        api_post("/master-data/routings", {
            "routing": {"code": rt_code, "name": "智能手机主板完整工艺路线", "status": "active"},
            "items": [
                {"operationId": ops_map.get("OP-SMT-001"), "seqNo": 1, "standardTime": 2.5},
                {"operationId": ops_map.get("OP-REFLOW-001"), "seqNo": 2, "standardTime": 8.0},
                {"operationId": ops_map.get("OP-AOI-001"), "seqNo": 3, "standardTime": 1.5},
                {"operationId": ops_map.get("OP-ICT-001"), "seqNo": 4, "standardTime": 2.0},
                {"operationId": ops_map.get("OP-ASSY-001"), "seqNo": 5, "standardTime": 5.0},
                {"operationId": ops_map.get("OP-BURNIN-001"), "seqNo": 6, "standardTime": 120.0},
                {"operationId": ops_map.get("OP-PACK-001"), "seqNo": 7, "standardTime": 1.0},
            ]
        })
        routings = api_get("/master-data/routings?pageSize=50")
        if routings and isinstance(routings, dict) and "records" in routings:
            for r in routings["records"]:
                if r["code"] == rt_code:
                    routing_map[rt_code] = r["id"]
                    break
        ok(f"智能手机主板工艺路线")

    # 1.4 产线
    print("\n1.4 产线...")
    existing_lines = api_get("/master-data/lines")
    lines_map = {}
    if isinstance(existing_lines, list):
        lines_map = {r["code"]: r["id"] for r in existing_lines}
        for code in lines_map:
            ok(f"{code} (已存在)")
    else:
        fail("无产线数据")

    # 1.5 设备
    print("\n1.5 创建设备...")
    equip_resp = api_get("/master-data/equipment?pageSize=50")
    existing_equip = {}
    if isinstance(equip_resp, dict) and "records" in equip_resp:
        existing_equip = {r["code"]: r["id"] for r in equip_resp["records"]}
    elif isinstance(equip_resp, list):
        existing_equip = {r["code"]: r["id"] for r in equip_resp}

    equip_map = {}
    line_id = list(lines_map.values())[0] if lines_map else None
    for equip in [
        ("EQ-SMT-001", "SMT贴片机 #1", "Yamaha YSM20R", "S01", "SMT贴片"),
        ("EQ-SMT-002", "SMT贴片机 #2", "Yamaha YSM20R", "S01", "SMT贴片"),
        ("EQ-REFLOW-001", "回流焊炉 #1", "Heller 1913", "S01", "回流焊"),
        ("EQ-REFLOW-002", "回流焊炉 #2", "Heller 1913", "S01", "回流焊"),
        ("EQ-AOI-001", "AOI检测机 #1", "Koh Young KY8030", "S01", "AOI检测"),
        ("EQ-ICT-001", "ICT测试机 #1", "Teradyne TS-128", "S01", "ICT测试"),
        ("EQ-ASSY-001", "自动组装机 #1", "Fanuc CRX-25iA", "S01", "组装"),
        ("EQ-BURNIN-001", "老化柜 #1", "ESPEC", "S01", "老化测试"),
        ("EQ-PACK-001", "自动包装机 #1", "Syntegon", "S01", "包装"),
    ]:
        code, name, model, station, category = equip
        if code in existing_equip:
            equip_map[code] = existing_equip[code]
            ok(f"{name} (已存在)")
        else:
            api_post("/master-data/equipment", {
                "code": code, "name": name, "model": model,
                "stationCode": station, "category": category,
                "status": "active", "lineId": line_id
            })
            equip_list = api_get("/master-data/equipment?pageSize=50")
            if isinstance(equip_list, dict) and "records" in equip_list:
                for r in equip_list["records"]:
                    if r["code"] == code:
                        equip_map[code] = r["id"]
                        break
            elif isinstance(equip_list, list):
                for r in equip_list:
                    if r["code"] == code:
                        equip_map[code] = r["id"]
                        break
            ok(f"{name}")

    # 1.6 不良代码
    print("\n1.6 不良代码...")
    existing_defects = api_get("/master-data/defect-codes")
    defect_codes = {}
    if isinstance(existing_defects, list):
        defect_codes = {r["code"]: r["id"] for r in existing_defects}

    defect_map = {}
    for dc in [
        ("DC-001", "焊锡桥接", "SMT", "焊锡桥接导致短路"),
        ("DC-002", "元件偏移", "SMT", "贴片元件位置偏移"),
        ("DC-003", "空焊", "SMT", "焊点未形成"),
        ("DC-004", "少锡", "SMT", "焊锡量不足"),
        ("DC-005", "虚焊", "焊接", "焊点虚焊"),
        ("DC-006", "短路", "电气", "电路短路"),
        ("DC-007", "开路", "电气", "电路开路"),
        ("DC-008", "外观不良", "外观", "外观缺陷"),
        ("DC-009", "尺寸超差", "尺寸", "尺寸超出公差范围"),
        ("DC-010", "功能失效", "功能", "功能测试不通过"),
    ]:
        code, name, cat, desc = dc
        if code in defect_codes:
            defect_map[code] = defect_codes[code]
            ok(f"{name} (已存在)")
        else:
            api_post("/master-data/defect-codes", {
                "code": code, "name": name, "category": cat,
                "description": desc, "status": "active"
            })
            defects = api_get("/master-data/defect-codes")
            if isinstance(defects, list):
                for r in defects:
                    if r["code"] == code:
                        defect_map[code] = r["id"]
                        break
            ok(f"{name}")

    return ops_map, prods_map, routing_map, lines_map, equip_map, defect_map


# ============ 阶段2: 创建工单并模拟生产 ============
def simulate_production(ops_map, prods_map, routing_map, lines_map, equip_map, defect_map):
    print("\n" + "="*60)
    print("阶段2: 创建工单并模拟生产流程")
    print("="*60)

    # 获取班组和人员
    teams = api_get("/master-data/teams?pageSize=50")
    employees = api_get("/master-data/employees?pageSize=50")
    team_id = teams[0]["id"] if isinstance(teams, list) and teams else None
    emp_id = employees[0]["id"] if isinstance(employees, list) and employees else None

    # 获取工艺路线工序
    rt_id = routing_map.get("RT-MB-FULL")
    if not rt_id:
        print("  无工艺路线，跳过工单创建")
        return [], []

    rt_items = api_get(f"/master-data/routings/{rt_id}/items")
    if not rt_items or not isinstance(rt_items, list):
        print("  无工艺路线工序，跳过")
        return [], []

    rt_items.sort(key=lambda x: x["seqNo"])
    op_ids = [item["operationId"] for item in rt_items]

    line_ids = list(lines_map.values())
    if not line_ids:
        print("  无产线，跳过")
        return [], []

    wo_ids = []
    product_id = prods_map.get("PROD-SMB-001", list(prods_map.values())[0] if prods_map else None)
    product_code = "PROD-SMB-001"
    product_name = "智能手机主板 V3.2"

    # 模拟从6月1日到6月7日的生产数据
    for day_offset in range(7, 0, -1):
        plan_date = datetime(2026, 6, day_offset, 8, 0, 0)
        day_str = f"6月{day_offset}日"

        num_orders = random.randint(1, 2)
        for _ in range(num_orders):
            plan_qty = random.choice([200, 500, 1000])
            line_id = random.choice(line_ids)
            priority = random.choice(["high", "normal", "low"])

            print(f"\n  [{day_str}] 创建工单 (计划量:{plan_qty}, 优先级:{priority})...")

            resp = api_post("/work-orders", {
                "productId": product_id,
                "productCode": product_code,
                "productName": product_name,
                "routingId": rt_id,
                "planQty": plan_qty,
                "lineId": line_id,
                "teamId": team_id,
                "priority": priority,
                "remark": f"客户订单 - {day_str}生产",
                "planStartTime": format_time(plan_date),
                "planEndTime": format_time(plan_date + timedelta(hours=8))
            })
            if not resp:
                fail(f"创建工单失败")
                continue

            wo_id = resp.get("id")
            if not wo_id:
                fail("工单无ID")
                continue

            wo_ids.append(wo_id)
            ok(f"工单 #{wo_id}")

            # 发布和启动工单
            api_put(f"/work-orders/{wo_id}/release", None)
            api_put(f"/work-orders/{wo_id}/start", None)

            # 模拟报工（仅报第一道工序，后续工序需工单仍处于生产中状态）
            actual_start = plan_date + timedelta(minutes=30)
            for seq_idx, op_id in enumerate(op_ids[:1]):  # 只报第一道工序
                # 找到工序名称
                op_name = "未知"
                for k, v in ops_map.items():
                    if v == op_id:
                        op_name = k
                        break

                reported_qty = plan_qty - random.randint(0, int(plan_qty * 0.03))
                good_qty = reported_qty - random.randint(0, int(reported_qty * 0.06))

                report_body = {
                    "workOrderId": wo_id,
                    "operationId": op_id,
                    "reportQty": reported_qty,
                    "goodQty": good_qty,
                    "defectQty": reported_qty - good_qty,
                    "reportTime": format_time(actual_start + timedelta(hours=seq_idx)),
                    "employeeId": emp_id,
                    "lineId": line_id,
                    "remark": f"{day_str} 第{seq_idx+1}道工序报工"
                }

                resp = api_post("/reports", report_body)
                if resp and resp.get("id"):
                    ok(f"  工序{seq_idx+1}({op_name}): 报工{reported_qty}件 良品{good_qty}")

                    # 如果有不良品，创建不良记录
                    if reported_qty > good_qty:
                        defect_qty = reported_qty - good_qty
                        dc_codes = random.sample(list(defect_map.keys()), min(2, len(defect_map)))
                        for dc_code in dc_codes:
                            qty = max(1, defect_qty // len(dc_codes))
                            api_post("/defects", {
                                "workOrderId": wo_id,
                                "defectCodeId": defect_map[dc_code],
                                "defectQty": qty,
                                "reportId": resp["id"],
                                "operationId": op_id,
                                "remark": f"{day_str} 不良"
                            })
                            ok(f"    不良: {dc_code} x{qty}")
                else:
                    fail(f"  工序{seq_idx+1} 报工失败")

            # 完工和关闭工单
            api_put(f"/work-orders/{wo_id}/complete", None)
            api_put(f"/work-orders/{wo_id}/close", None)

    # 创建异常记录
    print("\n  创建异常记录...")
    exception_types = api_get("/master-data/exception-types")
    if isinstance(exception_types, list) and exception_types and wo_ids:
        ex_desc = [
            "SMT贴片机吸嘴堵塞，元件贴装偏移",
            "回流焊炉温曲异常，焊点不饱满",
            "AOI检测相机光源故障，误报率升高",
            "ICT测试探针磨损，接触不良",
            "组装线机械臂定位偏差，精度超差",
            "老化柜温度失控，产品过温",
            "包装机封口不良，密封性不达标",
            "产线电力波动，设备重启",
            "物料供应中断，生产线待料",
            "操作员误操作导致批量不良",
        ]
        for _ in range(min(8, len(wo_ids))):
            ex_type = random.choice(exception_types)
            ex_day = random.randint(1, 7)
            ex_hour = random.randint(8, 18)
            resp = api_post("/exceptions", {
                "exceptionTypeId": ex_type["id"],
                "exceptionLevel": random.choice(["L1", "L2", "L3"]),
                "workOrderId": random.choice(wo_ids),
                "lineId": random.choice(line_ids),
                "equipmentId": random.choice(list(equip_map.values())) if equip_map else None,
                "description": random.choice(ex_desc),
                "isPausedWorkOrder": False,  # 工单已关闭，不再暂停
                "reportedBy": emp_id,
                "reportedTime": format_time(datetime(2026, 6, ex_day, ex_hour, 0, 0))
            })
            if resp and resp.get("id"):
                ex_id = resp["id"]
                ok(f"异常 #{ex_id}: {ex_type['name']}")

                # 部分接受处理
                if random.random() < 0.6:
                    api_put(f"/exceptions/{ex_id}/accept", None)
                    if random.random() < 0.7:
                        process_result = random.choice(["已修复", "已更换备件", "已调整参数", "已重新校准"])
                        api_put(f"/exceptions/{ex_id}/process?result={process_result}", None)
                        api_put(f"/exceptions/{ex_id}/close", None)

    return wo_ids, prods_map


# ============ 阶段3: 创建序列号 ============
def create_serial_numbers(wo_ids, prods_map):
    print("\n" + "="*60)
    print("阶段3: 创建序列号数据")
    print("="*60)

    if not wo_ids:
        fail("无工单，无法创建序列号")
        return

    product_id = list(prods_map.values())[0] if prods_map else None
    for wo_id in wo_ids[:5]:
        count = random.randint(10, 30)
        serial_nos = []
        for i in range(count):
            serial_nos.append(f"SN{datetime.now().strftime('%y%m%d')}{wo_id:04d}{i:04d}")

        resp = api_post("/serial-numbers/batch", {
            "workOrderId": wo_id,
            "productId": product_id,
            "serialNos": serial_nos,
            "qualityStatus": "good",
            "lotNo": f"LOT-{datetime.now().strftime('%y%m%d')}-{wo_id:03d}"
        })
        if resp:
            inserted = resp.get("inserted", 0)
            ok(f"工单#{wo_id}: 创建{inserted}/{count}个序列号")
        else:
            fail(f"工单#{wo_id}: 序列号创建失败")


# ============ 阶段4: 系统功能验证 ============
def verify_system():
    print("\n" + "="*60)
    print("阶段4: 系统功能验证")
    print("="*60)

    checks = [
        ("生产看板", "/dashboard/production", "dict"),
        ("质量看板", "/dashboard/quality", "dict"),
        ("异常看板", "/dashboard/exception", "dict"),
        ("产线状态", "/dashboard/line-status", "list"),
        ("生产趋势", "/dashboard/production-trend?days=7", "list"),
        ("不良TOP", "/dashboard/defect-top?limit=5", "list"),
        ("异常分布", "/dashboard/exception-by-level", "dict"),
        ("工序良率", "/dashboard/operation-quality?days=30", "list"),
    ]

    for name, path, expected_type in checks:
        data = api_get(path)
        if data is not None:
            if expected_type == "list":
                ok(f"{name}: {len(data) if isinstance(data, list) else '?'} 条")
            elif expected_type == "dict":
                ok(f"{name}: 正常")
            else:
                ok(f"{name}")
        else:
            fail(name)

    # 工单列表
    print("\n4.9 工单列表...")
    data = api_get("/work-orders?pageSize=5")
    if data and isinstance(data, dict) and "records" in data:
        ok(f"工单总数: {data['total']} 条")
        for r in data["records"][:3]:
            print(f"    {r['workOrderNo']}: {r['status']} {r.get('progressPercent',0)}%")
    else:
        fail("工单列表")

    # 序列号
    print("\n4.10 序列号与追溯...")
    data = api_get("/serial-numbers/page?pageSize=3")
    if data and isinstance(data, dict) and "records" in data:
        ok(f"序列号总数: {data['total']} 条")
        if data["records"]:
            sn = data["records"][0]["serialNo"]
            detail = api_get(f"/serial-numbers/by-no/{sn}")
            if detail:
                ok(f"序列号追溯: {sn} (状态:{detail.get('status','?')})")
    else:
        fail("序列号")

    # 审计日志
    print("\n4.11 审计日志...")
    data = api_get("/audit-logs?pageSize=1")
    if data:
        if isinstance(data, dict):
            total = data.get("total", len(data.get("records", [])))
        else:
            total = len(data) if isinstance(data, list) else "?"
        ok(f"审计日志: {total} 条")
    else:
        fail("审计日志")

    # 权限系统
    print("\n4.12 权限系统...")
    data = api_get("/system/roles")
    if isinstance(data, list):
        ok(f"角色: {len(data)} 个")
    else:
        fail("角色")

    data = api_get("/system/permissions")
    if isinstance(data, list):
        ok(f"权限: {len(data)} 个")
    else:
        fail("权限")

    # 异常列表
    print("\n4.13 异常列表...")
    data = api_get("/exceptions?pageSize=5")
    if data and isinstance(data, dict) and "records" in data:
        ok(f"异常总数: {data['total']} 条")
        for r in data["records"][:3]:
            print(f"    {r['exceptionNo']}: {r['status']} L{r.get('exceptionLevel','?')}")
    else:
        fail("异常列表")

    # 不良记录
    print("\n4.14 不良记录...")
    data = api_get("/defects?pageSize=5")
    if data and isinstance(data, dict) and "records" in data:
        ok(f"不良记录总数: {data['total']} 条")
    else:
        fail("不良记录")

    print("\n" + "="*60)
    print(green("✓ 系统功能验证全部完成！"))
    print("="*60)


# ============ 主流程 ============
def main():
    if not login():
        sys.exit(1)

    ops_map, prods_map, routing_map, lines_map, equip_map, defect_map = create_master_data()
    wo_ids, _ = simulate_production(ops_map, prods_map, routing_map, lines_map, equip_map, defect_map)
    create_serial_numbers(wo_ids, prods_map)
    verify_system()


if __name__ == "__main__":
    main()