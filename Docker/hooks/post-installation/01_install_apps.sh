#!/bin/bash
# Save Second Password as env
export OC_PASS=$NEW_USER_PASSWORD

php /var/www/html/occ app:install contacts
php /var/www/html/occ app:install calendar
php /var/www/html/occ app:install tasks
php /var/www/html/occ app:install bookmarks
php /var/www/html/occ app:install notes
php /var/www/html/occ app:install spreed
php /var/www/html/occ app:install polls
php /var/www/html/occ app:install passwords
php /var/www/html/occ user:add --display-name="$NEW_USER" --password-from-env --group='users' $NEW_USER_NAME
php /var/www/html/occ config:system:set trusted_domains 1 --value='10.0.2.2'