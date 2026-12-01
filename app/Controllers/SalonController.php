<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Core\SalonStore;
use App\Core\Security;

final class SalonController
{
    public function index(): void
    {
        $pdo = SalonStore::db();
        $admin = SalonStore::admin();
        if ($admin) {
            $stmt=$pdo->prepare('SELECT * FROM salons WHERE id=?'); $stmt->execute([$admin['salon_id']]); $salon=$stmt->fetch();
            if (!$salon) { $this->logout(false); header('Location: '.url('/')); exit; }
            $sid=$admin['salon_id'];
            $stmt=$pdo->prepare("SELECT a.*,s.name service_name,s.price,w.name worker_name FROM salon_appointments a JOIN salon_services s ON s.id=a.service_id JOIN salon_workers w ON w.id=a.worker_id WHERE a.salon_id=? ORDER BY (a.starts_at >= NOW()) DESC,a.starts_at ASC"); $stmt->execute([$sid]); $appointments=$stmt->fetchAll();
            $stmt=$pdo->prepare("SELECT COUNT(*) appointments,COALESCE(SUM(a.status='pending'),0) pending,COALESCE(SUM(CASE WHEN a.status='completed' AND DATE(a.starts_at)=CURDATE() THEN s.price ELSE 0 END),0) takings_today FROM salon_appointments a JOIN salon_services s ON s.id=a.service_id WHERE a.salon_id=?");$stmt->execute([$sid]);$summary=$stmt->fetch();
            $stmt=$pdo->prepare('SELECT * FROM salon_services WHERE salon_id=? ORDER BY active DESC,name'); $stmt->execute([$sid]); $services=$stmt->fetchAll();
            $stmt=$pdo->prepare('SELECT * FROM salon_workers WHERE salon_id=? ORDER BY available DESC,name'); $stmt->execute([$sid]); $workers=$stmt->fetchAll();
            $stmt=$pdo->prepare('SELECT * FROM salon_media WHERE salon_id=? ORDER BY created_at DESC'); $stmt->execute([$sid]); $media=$stmt->fetchAll();
            $csrf=Security::csrfToken(); require __DIR__.'/../Views/salon/admin.php'; return;
        }
        $csrf=Security::csrfToken(); $error=($_SESSION['salon_error']??null); unset($_SESSION['salon_error']);
        require __DIR__.'/../Views/salon/portal.php';
    }

    public function register(): void
    {
        $pdo=SalonStore::db();
        $name=trim((string)($_POST['salon_name']??'')); $owner=trim((string)($_POST['owner_name']??'')); $email=strtolower(trim((string)($_POST['email']??''))); $phone=trim((string)($_POST['phone']??'')); $address=trim((string)($_POST['address']??'')); $password=(string)($_POST['password']??'');
        if ($name===''||$owner===''||!filter_var($email,FILTER_VALIDATE_EMAIL)||strlen($password)<10) { $this->fail('Please fill in all required details. Use a valid email and a password with at least 10 characters.'); }
        $base=Security::slug($name); $slug=$base; $n=2;
        $check=$pdo->prepare('SELECT 1 FROM salons WHERE slug=?'); while(true){$check->execute([$slug]);if(!$check->fetchColumn())break;$slug=$base.'-'.$n++;}
        try { $pdo->beginTransaction();
            $stmt=$pdo->prepare('INSERT INTO salons(name,slug,email,phone,address) VALUES(?,?,?,?,?)'); $stmt->execute([$name,$slug,$email,$phone?:null,$address?:null]); $sid=(int)$pdo->lastInsertId();
            $stmt=$pdo->prepare('INSERT INTO salon_admins(salon_id,name,email,password_hash) VALUES(?,?,?,?)'); $stmt->execute([$sid,$owner,$email,password_hash($password,PASSWORD_DEFAULT)]); $aid=(int)$pdo->lastInsertId();
            $stmt=$pdo->prepare('INSERT INTO salon_services(salon_id,name,description,duration,price) VALUES(?,?,?,?,?)'); foreach([['Signature cut',45,48],['Wash & blow dry',45,38],['Colour & gloss',90,95]] as $s)$stmt->execute([$sid,$s[0],'',$s[1],$s[2]]);
            $stmt=$pdo->prepare('INSERT INTO salon_workers(salon_id,name,role,available) VALUES(?,?,?,1)');$stmt->execute([$sid,$owner,'Salon owner']);
            $pdo->commit(); session_regenerate_id(true); $_SESSION['salon_id']=$sid;$_SESSION['salon_admin_id']=$aid;$_SESSION['salon_admin_name']=$owner;$_SESSION['salon_name']=$name; header('Location: '.url('/'));exit;
        } catch (\Throwable $e) { if($pdo->inTransaction())$pdo->rollBack(); $this->fail('We could not register this salon. Check whether this email is already in use.'); }
    }

    public function login(): void
    {
        $pdo=SalonStore::db();$email=strtolower(trim((string)($_POST['email']??'')));$stmt=$pdo->prepare('SELECT a.*,s.name salon_name FROM salon_admins a JOIN salons s ON s.id=a.salon_id WHERE a.email=?');$stmt->execute([$email]);$row=$stmt->fetch();
        if(!$row||!password_verify((string)($_POST['password']??''),$row['password_hash']))$this->fail('Email or password was not recognized.');
        session_regenerate_id(true);$_SESSION['salon_id']=(int)$row['salon_id'];$_SESSION['salon_admin_id']=(int)$row['id'];$_SESSION['salon_admin_name']=$row['name'];$_SESSION['salon_name']=$row['salon_name'];header('Location: '.url('/'));exit;
    }

    public function logout(bool $redirect=true): void
    { unset($_SESSION['salon_id'],$_SESSION['salon_admin_id'],$_SESSION['salon_admin_name'],$_SESSION['salon_name']); if($redirect){header('Location: '.url('/'));exit;} }

    public function saveService(): void
    {
        $admin=$this->requireAdmin();$pdo=SalonStore::db();$name=trim((string)($_POST['name']??''));$duration=max(5,min(600,(int)($_POST['duration']??30)));$price=max(0,(float)($_POST['price']??0));$id=(int)($_POST['id']??0);
        if($name==='')$this->fail('A service name is required.');
        if($id){$q=$pdo->prepare('UPDATE salon_services SET name=?,description=?,duration=?,price=?,active=? WHERE id=? AND salon_id=?');$q->execute([$name,trim((string)($_POST['description']??'')),$duration,$price,isset($_POST['active'])?1:0,$id,$admin['salon_id']]);}
        else{$q=$pdo->prepare('INSERT INTO salon_services(salon_id,name,description,duration,price) VALUES(?,?,?,?,?)');$q->execute([$admin['salon_id'],$name,trim((string)($_POST['description']??'')),$duration,$price]);}
        $this->done('Service saved.');
    }

    public function saveWorker(): void
    {
        $admin=$this->requireAdmin();$pdo=SalonStore::db();$name=trim((string)($_POST['name']??''));if($name==='')$this->fail('A worker name is required.');$id=(int)($_POST['id']??0);
        if($id){$q=$pdo->prepare('UPDATE salon_workers SET name=?,role=?,available=? WHERE id=? AND salon_id=?');$q->execute([$name,trim((string)($_POST['role']??'')),isset($_POST['available'])?1:0,$id,$admin['salon_id']]);}
        else{$q=$pdo->prepare('INSERT INTO salon_workers(salon_id,name,role,available) VALUES(?,?,?,?)');$q->execute([$admin['salon_id'],$name,trim((string)($_POST['role']??'')),isset($_POST['available'])?1:0]);}
        $this->done('Worker availability saved.');
    }

    public function bookingStatus(): void
    {
        $admin=$this->requireAdmin();$status=(string)($_POST['status']??'');if(!in_array($status,['confirmed','checked_in','completed','cancelled'],true))$this->fail('Invalid appointment status.');$q=SalonStore::db()->prepare('UPDATE salon_appointments SET status=? WHERE id=? AND salon_id=?');$q->execute([$status,(int)($_POST['id']??0),$admin['salon_id']]);$this->done('Appointment updated.');
    }

    public function uploadMedia(): void
    {
        $admin=$this->requireAdmin();if(empty($_FILES['media']['tmp_name'])||$_FILES['media']['error']!==UPLOAD_ERR_OK)$this->fail('Choose an image or video to upload.');$f=$_FILES['media'];if($f['size']>50*1024*1024)$this->fail('Media must be smaller than 50 MB.');
        $mime=(new \finfo(FILEINFO_MIME_TYPE))->file($f['tmp_name']);$exts=['image/jpeg'=>'jpg','image/png'=>'png','image/webp'=>'webp','video/mp4'=>'mp4','video/webm'=>'webm','video/quicktime'=>'mov'];if(!isset($exts[$mime]))$this->fail('Use a JPG, PNG, WEBP, MP4, WEBM, or MOV file.');
        $dir=__DIR__.'/../../public/uploads/salon_media';if(!is_dir($dir)&&!mkdir($dir,0775,true))$this->fail('Media folder could not be created.');$file=bin2hex(random_bytes(16)).'.'.$exts[$mime];if(!move_uploaded_file($f['tmp_name'],$dir.'/'.$file))$this->fail('Upload did not complete.');$path='public/uploads/salon_media/'.$file;$q=SalonStore::db()->prepare('INSERT INTO salon_media(salon_id,file_path,media_type,caption) VALUES(?,?,?,?)');$q->execute([$admin['salon_id'],$path,str_starts_with($mime,'video/')?'video':'image',trim((string)($_POST['caption']??''))]);$this->done('Service media added to your public salon page.');
    }

    private function requireAdmin(): array { $admin=SalonStore::admin();if(!$admin){header('Location: '.url('/'));exit;}return $admin; }
    private function fail(string $message): never { $_SESSION['salon_error']=$message;header('Location: '.url('/'));exit; }
    private function done(string $message): never { $_SESSION['salon_notice']=$message;header('Location: '.url('/'));exit; }
}
