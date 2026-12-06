# Attendance backend

The only backend configuration file is `src/main/resources/application.properties`. It contains the local database connection, server port, trainer PIN, QR secret and remaining Spring settings. No local profile, config import or .env file is needed.

Start PostgreSQL first. The configured database is `lms_attendance` on `127.0.0.1:5442`.

From this folder, start the backend manually:
```powershell
mvn spring-boot:run
```

Backend: http://127.0.0.1:8081  
Health: http://127.0.0.1:8081/api/health

Use a separate terminal for the frontend:
```powershell
cd ../frontend
npm install
npm run dev
```

Frontend: http://127.0.0.1:5173. Its `/api` proxy points to backend port 8081. Run both services for frontend development; Maven does not start Vite.

Stop a running backend with **Ctrl+C** before `mvn clean install` on Windows. If an empty generated `target` directory is read-only, `attrib -R target` clears that directory's read-only flag.

To package the frontend into the backend JAR, run `npm run build` in `../frontend` before `mvn package`. Maven embeds `../frontend/dist`. The JAR serves the frontend too; this is separate from Vite development.

For deployment, standard Spring environment variables such as `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_QR_SECRET`, `APP_TRAINER_PIN`, `SERVER_PORT` and `SERVER_ADDRESS` can override the file.

