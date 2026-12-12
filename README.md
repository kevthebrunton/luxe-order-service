# LuxeRetail inventory-service (demo for Case Study 4)

Small Spring Boot API used to show the DevSecOps pipeline running.

Endpoints: `GET /inventory/{id}`, `POST /inventory/{id}/reserve`, `GET /actuator/health`
Sample SKUs: `sku-1001` (100 units), `sku-1002` (5 units)

## Run locally
    mvn verify
    mvn spring-boot:run
    curl localhost:8080/inventory/sku-1002
    curl -X POST localhost:8080/inventory/sku-1002/reserve

## Run in Docker
    docker build -t inventory-service .
    docker run -p 8080:8080 inventory-service
    trivy image inventory-service        # take a screenshot of the report

## Run the pipeline (screenshots for the presentation)
1. Create a GitHub repo, push this folder to `main`.
2. Open the Actions tab: Build, Dependency-Check, Docker build and Trivy run automatically.
3. Optional Sonar: add repo secrets `SONAR_TOKEN`, `SONAR_HOST_URL` (SonarCloud works too).
4. Optional: add repo secret `NVD_API_KEY` (free) so Dependency-Check runs fast.

## Show a security gate failing (great evidence)
Add an old vulnerable library to `pom.xml` dependencies, push, and screenshot the failed run:

    <dependency>
      <groupId>org.apache.logging.log4j</groupId>
      <artifactId>log4j-core</artifactId>
      <version>2.14.1</version>
    </dependency>

Dependency-Check fails the build (Log4Shell, CVSS 10). Remove it and the pipeline turns green again.

## Deploy to Azure (needs Azure for Students or any subscription)
    az group create -n rg-luxe -l southeastasia
    az acr create -n <uniqueacrname> -g rg-luxe --sku Basic
    az containerapp env create -n luxe-env -g rg-luxe -l southeastasia
    az containerapp create -n inventory-service -g rg-luxe --environment luxe-env \
      --image <uniqueacrname>.azurecr.io/inventory-service:<tag> --registry-server <uniqueacrname>.azurecr.io \
      --target-port 8080 --ingress external --min-replicas 0 --max-replicas 10 \
      --scale-rule-name http-rule --scale-rule-type http --scale-rule-http-concurrency 50
    az containerapp revision set-mode -n inventory-service -g rg-luxe --mode multiple

Then add repo variables `DEPLOY=true`, `ACR_NAME`, `RESOURCE_GROUP` and repo secrets `AZURE_CLIENT_ID`,
`AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID` (set up OIDC federation for the GitHub repo in Microsoft Entra ID).
Delete the resource group afterwards to avoid charges: `az group delete -n rg-luxe`.

Note: stock is in memory here for simplicity. The real design keeps hot counters in Azure Cache for Redis
and the durable record in Cosmos DB.
