# Studio salon booking

Studio is a multi-salon booking and management system built with PHP, MySQL, and Apache. Each salon has a separate owner workspace and a public booking page. Clients can request an appointment without registering for an account.

## Run with XAMPP

1. Place the project in `C:\xampp\htdocs\salon-booking`.
2. Start Apache and MySQL in the XAMPP Control Panel.
3. In phpMyAdmin, import `database/salon_booking.sql`. This creates the salon database and its tables.
4. If your MySQL credentials differ from XAMPP defaults, edit `config/app.php`.
5. Open `http://localhost/salon-booking/` and register a salon. The registration creates its owner sign-in and separate workspace.

Each salon owner signs in with the email and password used during registration. From the workspace, the owner can manage services and prices, manage workers and their booking availability, review and update appointments, and add promotional photos or videos. The workspace shows a shareable public booking link for that salon.

Clients open the salon's public link to see its available services and promotional media. They can request a visit with their name and email without creating an account. Appointment records belong to the selected salon. Requests are pending until the salon confirms them; the booking form checks worker availability and overlapping service times.

## Notes

- Data is stored in MySQL, shared across browsers and devices. Passwords are hashed and state-changing forms use CSRF tokens.
- Media uploads are limited to 50 MB and supported image/video formats. Configure PHP's `upload_max_filesize` and `post_max_size` to allow the desired limit.
- Use HTTPS and secure session cookies before exposing the system to the public internet. Set appropriate database credentials and backups.
- Public appointment notifications are shown in the salon workspace; email and SMS delivery are not configured yet.

## Existing application

Legacy ClipWave source files remain in the project, but their routes are disabled. The root route opens the Studio salon system.
"# booking-system" 
