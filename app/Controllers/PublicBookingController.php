<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\SalonStore;
use App\Core\Security;

final class PublicBookingController
{
    public function show(): void
    {
        $pdo=SalonStore::db();$slug=trim((string)($_GET['salon']??''));$q=$pdo->prepare('SELECT * FROM salons WHERE slug=?');$q->execute([$slug]);$salon=$q->fetch();
        if(!$salon){http_response_code(404);$salon=null;$services=[];$workers=[];$media=[];$csrf=Security::csrfToken();$message='This salon page could not be found.';require __DIR__.'/../Views/salon/booking.php';return;}
        $sid=(int)$salon['id'];$q=$pdo->prepare('SELECT * FROM salon_services WHERE salon_id=? AND active=1 ORDER BY name');$q->execute([$sid]);$services=$q->fetchAll();$q=$pdo->prepare('SELECT * FROM salon_workers WHERE salon_id=? AND available=1 ORDER BY name');$q->execute([$sid]);$workers=$q->fetchAll();$q=$pdo->prepare('SELECT * FROM salon_media WHERE salon_id=? ORDER BY created_at DESC');$q->execute([$sid]);$media=$q->fetchAll();$csrf=Security::csrfToken();$message=$_SESSION['booking_message']??'';unset($_SESSION['booking_message']);require __DIR__.'/../Views/salon/booking.php';
    }

    public function create(): void
    {
        $pdo=SalonStore::db();$slug=trim((string)($_POST['salon']??''));$q=$pdo->prepare('SELECT id FROM salons WHERE slug=?');$q->execute([$slug]);$salon=$q->fetch();if(!$salon)$this->fail($slug,'Salon not found.');$sid=(int)$salon['id'];
        $name=trim((string)($_POST['client_name']??''));$email=strtolower(trim((string)($_POST['client_email']??'')));$phone=trim((string)($_POST['client_phone']??''));$service=(int)($_POST['service_id']??0);$worker=(int)($_POST['worker_id']??0);$date=(string)($_POST['date']??'');$time=(string)($_POST['time']??'');$notes=trim((string)($_POST['notes']??''));$dt=\DateTime::createFromFormat('!Y-m-d H:i',"$date $time");
        $dateErrors=$dt?\DateTime::getLastErrors():false;
        if($name===''||!filter_var($email,FILTER_VALIDATE_EMAIL)||!$dt||($dateErrors&&($dateErrors['warning_count']||$dateErrors['error_count']))||$dt<new \DateTime())$this->fail($slug,'Please enter a valid name, email, and future appointment date.');
        $q=$pdo->prepare('SELECT duration FROM salon_services WHERE id=? AND salon_id=? AND active=1');$q->execute([$service,$sid]);$serviceRow=$q->fetch();if(!$serviceRow)$this->fail($slug,'Please choose an available service.');
        $starts=$dt->format('Y-m-d H:i:s');$duration=(int)$serviceRow['duration'];$pdo->beginTransaction();$q=$pdo->prepare('SELECT id FROM salon_workers WHERE id=? AND salon_id=? AND available=1 FOR UPDATE');$q->execute([$worker,$sid]);if(!$q->fetch()){$pdo->rollBack();$this->fail($slug,'Please choose an available stylist.');}$q=$pdo->prepare("SELECT 1 FROM salon_appointments a JOIN salon_services s ON s.id=a.service_id WHERE a.salon_id=? AND a.worker_id=? AND a.status IN ('pending','confirmed','checked_in') AND a.starts_at < DATE_ADD(?, INTERVAL ? MINUTE) AND DATE_ADD(a.starts_at, INTERVAL s.duration MINUTE) > ? LIMIT 1");$q->execute([$sid,$worker,$starts,$duration,$starts]);if($q->fetchColumn()){$pdo->rollBack();$this->fail($slug,'That time overlaps another appointment. Please select another time.');}
        $q=$pdo->prepare("INSERT INTO salon_appointments(salon_id,service_id,worker_id,client_name,client_email,client_phone,starts_at,notes,status) VALUES(?,?,?,?,?,?,?,?, 'pending')");$q->execute([$sid,$service,$worker,$name,$email,$phone?:null,$starts,$notes?:null]);$pdo->commit();$_SESSION['booking_message']='Your appointment request has been sent. The salon will confirm it shortly.';header('Location: '.url('/book?salon='.rawurlencode($slug)));exit;
    }

    private function fail(string $slug,string $message): never {$_SESSION['booking_message']=$message;header('Location: '.url('/book?salon='.rawurlencode($slug)));exit;}
}
