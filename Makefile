.PHONY: backend-test frontend-install frontend-build docker-up docker-down

backend-test:
	cd backend && mvn test

frontend-install:
	cd frontend && npm install

frontend-build:
	cd frontend && npm run build

docker-up:
	docker compose up --build

docker-down:
	docker compose down
