setup-docker:
	docker network create devops-network
	docker compose up -d

remove-docker:
	docker compose down --rmi all --volumes
	docker network rm devops-network

login-docker-hub:
	docker login

logout-docker-hub:
	docker logout

build-docker-image:
	docker build -t $(USER)/$(NAME):latest .

pull-docker-image:
	docker pull $(USER)/$(NAME):latest

push-docker-image:
	docker push $(USER)/$(NAME):latest

run-aplication:
	./gradlew bootRun

run-all-tests:
	./gradlew test

run-unit-test:
	./gradlew test --tests ProdutoServiceTest

run-integration-test:
	./gradlew test --tests ProdutoControllerTest