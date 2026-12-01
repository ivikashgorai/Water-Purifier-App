const admin = require("firebase-admin");
const fs = require("fs");
const path = require("path");

const keyPath = path.join(__dirname, "serviceAccountKey.json");
if (!fs.existsSync(keyPath)) {
  console.error("Missing scripts/serviceAccountKey.json. Download it from Firebase Project Settings -> Service accounts.");
  process.exit(1);
}

const serviceAccount = require(keyPath);
admin.initializeApp({
  credential: admin.credential.cert(serviceAccount),
});

const db = admin.firestore();

async function seedProducts() {
  const products = JSON.parse(fs.readFileSync(path.join(__dirname, "products.json"), "utf8"));
  const batch = db.batch();

  products.forEach((product) => {
    const ref = db.collection("products").doc(product.id);
    batch.set(ref, {
      ...product,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
  });

  await batch.commit();
  console.log(`Successfully seeded ${products.length} products into Firestore.`);
}

seedProducts()
  .then(() => process.exit(0))
  .catch((err) => {
    console.error("Seed failed:", err);
    process.exit(1);
  });
