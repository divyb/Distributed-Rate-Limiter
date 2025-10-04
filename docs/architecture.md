# Architecture

## System Overview
```mermaid
graph TB
    Client[Client Application] --> API[Rate Limiter API]
    
    API --> CB{Circuit Breaker}
    CB --> RLS[Rate Limiter Service]
    
    RLS --> SW[Sliding Window]
    RLS --> TB[Token Bucket]
    RLS --> FW[Fixed Window]
    
    SW --> Redis[(Redis<br/>Sorted Sets)]
    TB --> Redis
    FW --> Redis
    
    CB -->|Fallback| FO[Fail Open<br/>Allow Requests]
    
    Redis -->|Connection Pool| CP[Lettuce<br/>Connection Pool]
```