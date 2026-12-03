# Further enhancements

## Web version of the rental application

A web version would extend the classroom rental application with browser access to customer registration, classroom availability, reservations, and schedules. This is a proposed enhancement beyond the current console application and course requirements.

### Reuse of the console design

The existing domain model, application services, repository interfaces, and PostgreSQL rules provide the foundation for the web application. Booking validation and availability rules would remain shared, while web controllers and views would handle browser interaction. The console could continue to use the same application services through its existing interface.

This approach preserves the current separation of presentation, application logic, and persistence. Existing domain and database tests would provide a baseline for verifying consistent behavior across the two interfaces.

### Architecture and framework direction

A modular monolith would keep customer, classroom, and booking capabilities within one backend. MVC and ports and adapters would separate browser interaction from reusable application logic. The repository pattern and dependency injection would preserve clear boundaries between services and persistence.

Spring Boot is the proposed backend framework. A server-rendered frontend using Thymeleaf would suit the initial booking workflows. React and TypeScript would be an alternative if interactive calendars and richer browser behavior become central requirements. The choice would depend on the team's frontend needs and maintenance capacity.

### Managed database direction

Supabase PostgreSQL is a candidate for hosting the deployed application's database. Existing SQL and database constraints would remain relevant, while Docker PostgreSQL could continue supporting local development and isolated testing. The web backend would have separate application hosting.

The database transition would be assessed independently of the web interface. The approach would cover compatibility, staging validation, preservation of existing data, controlled cutover, and recovery. Connection configuration, credentials, and schema changes would be managed separately for development, testing, and production.

### Development priorities

The initial web scope would mirror the working console features: customer registration, room search, booking creation, and schedules. Authentication, customer ownership, staff permissions, and accessible browser workflows would form part of readiness for shared use.

Later enhancements could include cancellation, rescheduling, notifications, and audit history. These would be prioritized according to user needs after the core web workflows are validated.
