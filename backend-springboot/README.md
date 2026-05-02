# 宠物识别与诊疗后端（Spring Boot + MySQL + YOLO）

## 1. 技术栈
- JDK 17
- Spring Boot 3
- Spring Data JPA
- MySQL 8+
- Python YOLO 桥接脚本（由 Spring Boot 调用）

## 2. 目录
```text
backend-springboot/
  src/main/java/com/petmed
  src/main/resources/application.yml
  scripts/
    export_onnx.py
    yolo_bridge.py
  sql/init_schema.sql
```

## 3. PT 转 ONNX（只生成代码，不自动执行）
你要转换的模型路径：
`G:/model/oxford-iiit-pet/runs/yolov8_pet/weights/best.pt`

执行示例（你在本机 Python 环境执行）：
```bash
cd pet-med-system/backend-springboot
python scripts/export_onnx.py \
  --input "G:/model/oxford-iiit-pet/runs/yolov8_pet/weights/best.pt" \
  --output "G:/model/oxford-iiit-pet/runs/yolov8_pet/weights/best.onnx"
```

## 4. 数据库初始化
```sql
source sql/init_schema.sql;
```

## 5. 环境变量
可参考 `.env.example`，重点：
- `MYSQL_*`
- `YOLO_MODEL_PATH`
- `YOLO_PYTHON`
- `YOLO_SCRIPT_PATH`

推荐（按你现在的环境）：
```env
YOLO_PYTHON=D:/Anaconda3/envs/py312/python.exe
```

## 6. 启动后端
```bash
cd pet-med-system/backend-springboot
mvn spring-boot:run
```

默认端口：`http://127.0.0.1:8080`

## 7. API 兼容路径
- `GET /api/health`
- `POST/GET/PUT/DELETE /api/pets`
- `GET /api/recognitions/models`
- `POST /api/recognitions`
- `POST /api/recognitions/image`
- `POST /api/recognitions/video`
- `POST /api/recognitions/camera`
- `GET /api/recognitions`
- `GET /api/recognitions/{id}`
- `POST/GET /api/medical-records`
- `GET /api/medical-records/{id}`
- `POST/GET /api/diagnoses`
