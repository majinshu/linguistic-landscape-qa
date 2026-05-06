@echo off
curl -X POST -H "Content-Type: application/json" -d "{\"question\": \"道教文化\"}" http://localhost:8082/api/qa
pause