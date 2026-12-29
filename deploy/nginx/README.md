# Nginx (host)

1. Cài: `sudo apt install nginx certbot python3-certbot-nginx`
2. Sao chép `olp.conf` vào `/etc/nginx/conf.d/olp.conf`, thay `YOUR_DOMAIN`.
3. `sudo nginx -t && sudo systemctl reload nginx`
4. `sudo certbot --nginx -d YOUR_DOMAIN`

Thay đổi DNS, firewall hay cài đặt trên VPS do bạn tự thực hiện; repo này không làm thay.
