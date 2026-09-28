#!/bin/bash
# copy files
rm -rf /var/www/html/data/admin/files
mkdir /var/www/html/data/admin/files
cp -r /docker-entrypoint-hooks.d/before-starting/test-data/data/* /var/www/html/data/admin/files
php /var/www/html/occ files:scan --all
touch /var/www/html/init_finished.txt