# JA-Chat

Java • Sockets • Concurrency • Maven • Docker • SLF4J

![Java](https://img.shields.io/badge/Java-17-blue)
![Build](https://img.shields.io/badge/Build-Maven-orange)
![Docker](https://img.shields.io/badge/Docker-Ready-blue)

A multi-threaded TCP chat server built in pure Java using sockets and concurrency utilities.  
The project demonstrates thread-safe client handling, rate limiting, heartbeat monitoring, and Docker-based deployment.

---

## Overview

JA-Chat is a console-based client/server chat application.

It was built to demonstrate:

- Clean architecture separation
- Thread-safe client management
- Structured logging
- Graceful shutdown handling
- Configuration management
- Docker containerization

The server handles multiple clients concurrently using a thread pool.

---

## Architecture

- com.jachat →
  - ├── client → Client application
  - ├── server → Server application
  - ├── common → Shared models, enums, configuration
  - └── Main → CLI entry point

---

## Core Components

- **ClientRegistry** – Manages connected clients safely
- **ClientContext** – Holds per-client state
- **ClientService** – Handles commands and message logic
- **AppConfig** – Centralized configuration
- **Logging (SLF4J)** – Structured logging instead of System.out

---

## Features

- Multi-threaded server using ExecutorService
- Configurable max clients
- Rate limiting (messages per second)
- Heartbeat monitoring & timeout detection
- Admin commands (kick, mute, etc.)
- Graceful shutdown (Ctrl + C)
- Centralized application configuration
- Docker support

---

## Requirements

- Java 17+
- Maven 3.9+
- Docker (optional)

---

## Build

From project root:

```bash
mvn clean package
```

This generates a fat jar inside:

```bash
target/ja-chat-1.0.jar
```
---

## Run Locally

- Start Server
```bash
java -jar target/ja-chat-1.0.jar server
```
- Start Client
```bash
java -jar target/ja-chat-1.0.jar client -u <username>
``` 
*Replace `<username>` with your desired chat name.*

*Open multiple terminals to simulate multiple users.*

---

## Run With Docker
- Build Docker Image
```bash
docker build -t ja-chat .
```
- Run Server Container
```bash
docker run -p 1234:1234 ja-chat
```
*The server will start inside the container.*

*You can then run clients locally:*
```bash
java -jar target/ja-chat-1.0.jar client -u <username>
```

---

## Configuration

Configuration values are centralized in AppConfig, including:

1. [x] Server port
2. [x] Heartbeat interval
3. [x] Heartbeat timeout
4. [x] Admin password
5. [x] Maximum clients
6. [x] Rate limit (messages per second)

These can be extended to use environment variables in future versions.

---

## I tried to

I tried to focuses on:

1. [x] Clean separation of concerns
2. [x] Thread safety
3. [x] Minimal dependencies
4. [x] Production-style packaging
5. [x] Simple container deployment