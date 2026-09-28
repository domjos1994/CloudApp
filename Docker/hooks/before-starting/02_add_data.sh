#!/bin/bash
# copy files
rm -rf /var/www/html/data/$NEXTCLOUD_ADMIN_USER/files
mkdir /var/www/html/data/$NEXTCLOUD_ADMIN_USER/files
cp -r /docker-entrypoint-hooks.d/before-starting/test-data/data/* /var/www/html/data/$NEXTCLOUD_ADMIN_USER/files
php /var/www/html/occ files:scan --all
touch /var/www/html/init_finished.txt