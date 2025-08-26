#!/bin/bash

# AI Scrum Master MVP Setup Script
# This script sets up the development environment for the AI Scrum Master project

set -e  # Exit on any error

echo "🤖 AI Scrum Master - MVP Setup"
echo "================================"

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo "❌ Docker is not installed. Please install Docker first."
    echo "Visit: https://docs.docker.com/get-docker/"
    exit 1
fi

# Check if Docker Compose is installed
if ! command -v docker-compose &> /dev/null; then
    echo "❌ Docker Compose is not installed. Please install Docker Compose first."
    echo "Visit: https://docs.docker.com/compose/install/"
    exit 1
fi

# Check if .env file exists
if [ ! -f .env ]; then
    echo "📄 Creating .env file from template..."
    cp .env.example .env
    echo "✅ .env file created. Please edit it with your API keys:"
    echo "   - OPENAI_API_KEY: Get from https://platform.openai.com/api-keys"
    echo "   - PINECONE_API_KEY: Get from https://app.pinecone.io/"
    echo ""
    echo "⚠️  Please update the .env file with your actual API keys before proceeding."
    echo "   Run this script again after updating the .env file."
    exit 0
fi

# Validate that required environment variables are set
source .env

if [ -z "$OPENAI_API_KEY" ] || [ "$OPENAI_API_KEY" = "your_openai_api_key_here" ]; then
    echo "❌ Please set your OPENAI_API_KEY in the .env file"
    exit 1
fi

if [ -z "$PINECONE_API_KEY" ] || [ "$PINECONE_API_KEY" = "your_pinecone_api_key_here" ]; then
    echo "❌ Please set your PINECONE_API_KEY in the .env file"
    exit 1
fi

echo "✅ Environment variables validated"

# Create necessary directories if they don't exist
echo "📁 Creating project directories..."
mkdir -p backend/src/main/resources/db/migration
mkdir -p frontend/src/components
mkdir -p frontend/src/services
mkdir -p logs

echo "🐳 Building Docker containers..."

# Build backend container
echo "   Building backend (Spring Boot)..."
docker-compose build backend

# Build frontend container
echo "   Building frontend (React)..."
docker-compose build frontend

echo "🗄️  Starting database..."
docker-compose up -d postgres

# Wait for database to be ready
echo "   Waiting for PostgreSQL to be ready..."
sleep 10

# Run database migrations/setup
echo "   Setting up database schema..."
# This would run Flyway migrations in a real setup
# For MVP, we'll just ensure the database is accessible

echo "🚀 Starting all services..."
docker-compose up -d

echo ""
echo "✅ AI Scrum Master MVP is now running!"
echo ""
echo "🌐 Access the application:"
echo "   Frontend (React): http://localhost:3000"
echo "   Backend API:      http://localhost:8080/api"
echo "   Database:         localhost:5432 (user: scrum_user, db: scrum_master)"
echo ""
echo "📋 Useful commands:"
echo "   View logs:        docker-compose logs -f"
echo "   Stop services:    docker-compose down"
echo "   Restart:          docker-compose restart"
echo "   Clean rebuild:    docker-compose down && docker-compose build --no-cache"
echo ""
echo "📚 Next steps:"
echo "   1. Open http://localhost:3000 in your browser"
echo "   2. Check the dashboard and explore the AI features"
echo "   3. Add some test sprint data through the Sprint Management page"
echo "   4. Try the AI Assistant for context-aware queries"
echo ""
echo "🤖 Happy scrumming with AI assistance!"