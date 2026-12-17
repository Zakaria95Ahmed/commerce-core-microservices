# دليل النشر الإنتاجي على خادم VPS (Ubuntu 24.04 LTS — v1.2.0-rc1)

يوضح هذا الدليل خطوات تشغيل المنصة كاملةً (PostgreSQL 17 + Backend + Storefront SSR + Admin CSR + HTTPS التلقائي عبر Caddy) على خادم VPS خلال دقائق.

---

## 1. المتطلبات الموصى بها للخادم (VPS)
* **نظام التشغيل:** Ubuntu 24.04 LTS (64-bit)
* **الموارد:** 2 vCPU و4 GB RAM على الأقل (موصى به 4 vCPU / 8 GB RAM لمتاجر عالية الزيارات) و40 GB SSD.
* **النطاقات (DNS A Records):** وجّه السجلين التاليين إلى عنوان الـ IP العام للخادم:
  * `shop.yourdomain.com` → `<VPS_PUBLIC_IP>` (المتجر العام)
  * `admin.yourdomain.com` → `<VPS_PUBLIC_IP>` (لوحة الإدارة — معزولة ومحمية بـ `noindex`)

---

## 2. تجهيز الخادم وجدار الحماية (UFW) وDocker

```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y ca-certificates curl git ufw

# تفعيل جدار الحماية (SSH + HTTP + HTTPS فقط)
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow 443/udp
sudo ufw --force enable

# تثبيت Docker Engine & Docker Compose Plugin
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker "$USER"
newgrp docker
```

---

## 3. استنساخ المستودع وتهيئة الأسرار (`deploy/.env`)

```bash
git clone <YOUR_GITHUB_REPO_URL> /opt/ecommerce-platform
cd /opt/ecommerce-platform
cp deploy/.env.example deploy/.env
```

ولّد كلمات مرور قوية ومفتاح `JWT_SECRET` بطول 256-bit على الأقل:

```bash
echo "DB_PASSWORD=$(openssl rand -base64 24 | tr -dc 'A-Za-z0-9' | head -c 24)"
echo "JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')"
echo "GRAFANA_ADMIN_PASSWORD=$(openssl rand -base64 20 | tr -dc 'A-Za-z0-9' | head -c 20)"
```

حرّر ملف `deploy/.env` (`nano deploy/.env`) واضبط القيم الأساسية:
* `STORE_DOMAIN=shop.yourdomain.com`
* `ADMIN_DOMAIN=admin.yourdomain.com`
* `TLS_EMAIL=admin@yourdomain.com`
* `CORS_ALLOWED_ORIGINS=https://shop.yourdomain.com,https://admin.yourdomain.com`
* `AUTH_COOKIE_SECURE=true`
* `DB_PASSWORD`, `JWT_SECRET`, `GRAFANA_ADMIN_PASSWORD` بالقيم المولّدة أعلاه.

---

## 4. التشغيل والنشر الإنتاجي بأمر واحد (مع HTTPS تلقائي)

```bash
chmod +x scripts/vps-deploy.sh scripts/backup-db-media.sh scripts/restore-db-media.sh
bash scripts/vps-deploy.sh --tls
```

> **ملاحظة:** إذا كنت تنشر خلف Cloudflare Tunnel أو AWS ALB (حيث يُنهى الـ TLS خارجيًا)، استخدم خيار Nginx HTTP:
> `bash scripts/vps-deploy.sh --http`

بعد انتهاء السكربت بنجاح (`[PASS] Backend is UP & Healthy!`):
* المتجر العام: `https://shop.yourdomain.com`
* لوحة الإدارة: `https://admin.yourdomain.com`
* **أول إجراء أمني:** سجّل الدخول بحساب `superadmin` وغيّر كلمة المرور الافتراضية فورًا.

---

## 5. جدولة النسخ الاحتياطي اليومي وتجربة الاستعادة

### أ) جدولة نسخ احتياطي يومي (الساعة 3:00 فجرًا UTC) مع احتفاظ 14 يومًا:
```bash
(crontab -l 2>/dev/null; echo "0 3 * * * cd /opt/ecommerce-platform && RETENTION_DAYS=14 bash scripts/backup-db-media.sh >> /var/log/ecommerce-backup.log 2>&1") | crontab -
```

### ب) استعادة نسخة احتياطية والتحقق من بصمة `SHA-256`:
```bash
bash scripts/restore-db-media.sh /opt/ecommerce-platform/backups/<TIMESTAMP>
```

---

## 6. تشغيل لوحة المراقبة (Prometheus + Grafana — اختياري)
```bash
docker compose -f deploy/docker-compose.prod.yml -f deploy/docker-compose.vps-https.yml --env-file deploy/.env --profile observability up -d
```
*(منافذ Prometheus `9090` وGrafana `3001` مرتبطة بـ `127.0.0.1` فقط ويمكن الوصول إليها بأمان عبر SSH Tunnel).*