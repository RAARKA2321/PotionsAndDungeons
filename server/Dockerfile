FROM python:3.13-slim
WORKDIR /app
COPY server/requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY server/relay.py server/reports.py ./
USER 65534:65534
ENV PORT=8080
EXPOSE 8080
CMD ["python", "-u", "relay.py", "--websocket"]
