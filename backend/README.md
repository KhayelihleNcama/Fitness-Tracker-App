# Fitness-Tracker-App
**A native Android fitness tracking application built with Kotlin, Jetpack Compose, FastAPI and PostgreSQL.**

## Overview

FITTRACK is a mobile fitness tracking application designed to help users monitor their daily physical activities, record workouts, track calories burned and measure their fitness progress.

The application provides a centralized dashboard where users can monitor their fitness performance and review daily and weekly activity statistics.

This project is being developed as part of the **CodeAlpha App Development Internship**.

## Objectives

- Track daily physical activities.
- Record workouts and exercise duration.
- Monitor calories burned.
- Track daily step counts.
- Visualize fitness progress through charts and statistics.
- Store fitness records in a PostgreSQL database.

## Technology Stack

### Mobile Application
- Kotlin
- Android Studio
- Jetpack Compose

### Backend
- Python
- FastAPI
- REST API

### Database
- PostgreSQL

## System Architecture

The application follows a client-server architecture.

```text
Android Application
       |
       | REST API (HTTP)
       |
FastAPI Backend
       |
       | SQL
       |
PostgreSQL Database
```

The Android application communicates with the FastAPI backend, which processes requests and manages communication with the PostgreSQL database.

## Core Features

### 1. Fitness Dashboard
- Daily activity overview.
- Steps completed.
- Calories burned.
- Workout duration.
- Daily fitness goal progress.

### 2. Workout Tracking
- Add workout activities.
- Select exercise types.
- Record workout duration.
- Record calories burned.

### 3. Step Tracking
- Manually record daily steps.
- Set daily step goals.
- Monitor progress towards fitness targets.

### 4. Progress Analytics
- Daily fitness summaries.
- Weekly activity reports.
- Visual charts and progress indicators.

### 5. Workout History
- View previously recorded activities.
- Review workout details.
- Monitor fitness consistency.

## Project Structure

```text
FITTRACK/
│
├── android-app/
│   └── app/
│       └── src/
│
├── backend/
│   ├── main.py
│   ├── database.py
│   ├── models.py
│   ├── schemas.py
│   └── requirements.txt
│
├── database/
│   └── schema.sql
│
└── README.md
