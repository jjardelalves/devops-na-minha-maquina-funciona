setup-docker:
	docker network create devops-network
	docker compose up -d

run-aplication:
	./gradlew bootRun

run-all-tests:
	./gradlew test

run-unit-test:
	./gradlew test --tests OrderServiceTest

run-integration-test:
	./gradlew test --tests OrderControllerTest